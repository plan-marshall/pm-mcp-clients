# Findings in full: cli code full, pin fbf90c2ef

The short form of every finding, the head and the clusters are in `report.md`. Ids are given by severity, then by reader.

## Findings: blocker

### CC-001 · blocker · `epic cancel` ends the epic and its plans without the question the design requires
- Area: 2 Options and parameters / design against the code
- Where: `pm-operator epic cancel <epic_id>` in an interactive terminal, no further option
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:1052-1076`
- What the code does: after the gate and the two flag checks it never asks. Without `--reason` and without
  `--no-input` it takes `effectiveReason = "Cancelled by operator"` (1069), and it sends
  `payload.put("with_plans", !withoutPlans)` (1073), so the default cancels every plan of the epic. The `POST …/cancel`
  follows at once (1076). Only `--no-input` without a reason stops (1063-1067).
- Expected: the verb asks what the design names (plans too or left running, the reason) and sends only on the
  confirmation, as `plan cancel` does through `ActionSupport.endWork`.
- Why: `doc/design/terminal-client/19-actions.adoc:219` "`epic cancel` asks first (`epic.confirm-cancel` …): its plans
  cancelled too or left to run on (`--with-plans`, `--without-plans`), and the reason; confirmed, the epic is archived
  as cancelled"; `19-actions.adoc:53` "an argument answers its state, a missing one is asked (the reason of a cancel or
  an abandon too)".
- Reach: `pm-operator epic cancel relay-hardening` → `EpicCommand.CancelCommand.call()`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g01-commands-a-1
- Cluster: C3

### CC-002 · blocker · `PmOperator.call()` declares the generic `Exception`
- Area: 12 Java rules
- Where: the root command, every run without a verb
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:114`
- What the code does: `public Integer call() throws Exception`. The body throws only what `runFullScreen()` declares
  (`IOException`, 135) and what `PmConsole.run()` declares. Every other command of the list declares `IOException` or
  nothing. (`Factory.create … throws Exception`, 571, is forced by `CommandLine.IFactory` and is no breach.)
- Expected: the root declares the checked exceptions it can throw.
- Why: `CLAUDE.md` Code Standards, "Never catch or throw generic `Exception`/`RuntimeException` in production code";
  `java-core-patterns.md:40`. Rated blocker only because the brief's table rates a broken hard rule so; it has no
  visible effect.
- Reach: `pm-operator` (no verb).
- Status: new
- Old id: none (baseline=none)
- Main run: The scale of the skill rates a broken hard rule of `CLAUDE.md` a blocker. The main run counts as hard rules the lines of the Code Standards that say Never or Forbidden, for production code: this is the one such breach found. The rules on Javadoc, package texts and final fields (the polish findings of C9) and the generator rule for tests are not of that kind.
- Second look: reproduced
- Reader: g01-commands-a-2
- Cluster: C9

## Findings: major

### CC-003 · major · Three options of the design are not the options the verbs take (`--over-scope`, `--at-once`, `--time`)
- Area: 2 Options and parameters
- Where: `epic next <id> --over-scope|--no-over-scope`; `epic auto <id> --at-once <n>`; `plan <id> --time`,   `plan report <id> --time`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:765-771`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:866-872`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:147-191`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1302-1309`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:863-872`
- What the code does: `epic next` declares `--raise-scope` and `--no-raise`; the catalogue repeats those names
  (`control.epic.next.option.no_input`). `epic auto` declares the positional `on|off` and `--common-files` only.
  `plan` and `plan report` declare no `--time`. Each design spelling is an unknown option, exit `2`.
- Expected: the verbs take the options the design lists, or the design lists what the verbs take.
- Why: `doc/design/terminal-client/19-actions.adoc:37` "`epic next <epic_id> [--over-scope|--no-over-scope]`" and `:216`
  "which `--over-scope` answers yes and `--no-over-scope` no"; `19-actions.adoc:40` and `:241` "`epic auto <epic_id>
  --at-once <n>`"; `doc/design/terminal-client/01-commands.adoc:142`, `:247` and `16-plan-view.adoc:232` for `--time`;
  `24-reports.adoc:22` for `plan report … [--time]`. `01-commands.adoc:193`: "19 is the reference". `--time` is staged
  (ledger `.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-17-time-epics-reports-and-system.md:23`); the other
  two are in no staged plan I found.
- Reach: `pm-operator epic next e1 --over-scope`; `pm-operator epic auto e1 --at-once 2`; `pm-operator plan p1 --time`.
- Same pattern, found by another reader (x1-picocli-tree, `epic next` and `epic auto` do not carry the options the design names): `epic next` declares `--raise-scope` and `--no-raise`; `epic auto` declares the positional `on|off` and `--common-files` only. `--over-scope`, `--no-over-scope` and `--at-once` occur nowhere in `pm-operator/src/main/java`. The ledger `.plan/orchestrator/ui-improvements-3/` does not mention the rename.
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-17-time-epics-reports-and-system.md:23` deliverable 2 (holds `--time` only; `--over-scope` and `--at-once` are in no located file and no plan)
- Second look: reproduced
- Reader: g01-commands-a-3, x1-picocli-tree-7
- Cluster: C1

### CC-004 · major · Verbs of the specification with no registered command, outside the design's open list
- Area: 1 Command tree
- Where: `pm-operator plan timeline <plan_id>`, `pm-operator kit …`, `pm-operator workflows …`, `pm-operator harness …`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:98-110`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:49-77`, `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java:35`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:97-112`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:147`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:66-84`
- What the code does: `plan` registers eleven subcommands and no `timeline`; the word falls into the optional
  positional `planId` (147-150) and the real plan id is then the unmatched argument. The root registers 27 verbs,
  among them `client` (which neither document knows) and none named `harness`, `kit` or `workflows`.
- Expected: every verb of the command tree answers, or is listed as open with its owner.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:112` "`pm-operator plan timeline <plan_id>`", `doc/specification/cli-and-security/01-cli-and-installer.adoc:90-91` (`harness`), `doc/specification/cli-and-security/01-cli-and-installer.adoc:132-140` (`kit`,
  `workflows`); `doc/design/terminal-client/01-commands.adoc:71`, `:122-127`. The open list `01-commands.adoc:200`
  names twelve verbs and none of these four. Known in part: the rename `client` → `harness` is a work package
  (`doc/plans/harness-decision-log-hold-names.adoc:22`), and the ledger has the symptom of the missing `timeline`
  (`PLAN-UI3-15-printed-output-and-refusals.md:83`, CR2-115 "plan timeline blames the valid plan id").
- Reach: `pm-operator plan timeline p1`; `pm-operator kit`; `pm-operator harness status`.
- Same pattern, found by another reader (x1-picocli-tree, Three verbs of the specification and the design have no command and no document says they are open: `kit`, `plan timeline`, `config ecosystems`): The root registers 27 verbs, none named `kit`; `plan` registers eleven sub-commands, none named `timeline`, so the word is taken as the optional `<plan_id>` of `plan` and the real id is then refused as an argument; `config` registers seven of the design's eight aspects, `ecosystems` is not among them. The design's list of open verbs (`01-commands.adoc:200`) names twelve others and not these; `doc/Traceability.adoc`, `doc/ImplementationWatch.adoc`, `doc/implementation-watch/` and `doc/plans/` do not name them as not built either (searched, no hit).
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/located/cli-4-setup-projects.md:118-122` X-kit (kit never built, "a plan of its own"); `.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-21-harness-names-and-catalogue-routes.md:10-14` deliverable 1 (`client` to `harness`); `.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-15-printed-output-and-refusals.md:83` CR2-115 (symptom of the missing `timeline`); `workflows` is nowhere in the ledger
- Second look: reproduced
- Reader: g01-commands-a-4, x1-picocli-tree-6
- Cluster: C3

### CC-005 · major · `plan <id> --watch`, `--tokens` and `--components` are parsed and change nothing that is printed
- Area: 2 Options and parameters
- Where: `pm-operator plan <plan_id> --activity <task_id> --watch`; `pm-operator plan <plan_id> --tokens [--components]`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:166-174`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:347-368`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:679-730`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:229-235`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:257`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:414`
- What the code does: `watch`, `tokens` and `components` are read in three places only: the conflict check (229-235),
  the `--json` conflict (257) and the condition that keeps the full-screen view closed (413-414). `printActivity`
  reads the activity once and returns; `printProcessTree` prints the same tree and the one `tokens so far` line
  whatever the two token flags say.
- Expected: `--watch` follows the activity until `q`; `--tokens` prints the tokens by phase and by role and
  `--components` their raw components.
- Why: `doc/design/terminal-client/16-plan-view.adoc:119` "`plan <plan_id> --activity <task_id>` prints the same into
  the scrollback, and with `--watch` follows it until `q`"; `16-plan-view.adoc:232` "`--tokens` prints the tokens so far
  by phase and by role, and `--components` adds their raw components".
- Reach: the two calls above → `PlanCommand.call()` → `showOnePlan()`.
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-16-overview-and-plan-page.md:66` CR2-001 (major, `--tokens` and `--components`), located `.plan/orchestrator/ui-improvements-3/located/cli-3-plan-overview-reports.md:24`; `.plan/orchestrator/ui-improvements-3/located/cli-2-print-console-change.md:106` row 357 (`--watch` only skips the view), staged as CR2-357 in `PLAN-UI3-16-overview-and-plan-page.md:115`
- Second look: reproduced
- Reader: g01-commands-a-5
- Cluster: none

### CC-006 · major · `epic auto` reads every word but `on` as off, and sends an empty act without a word
- Area: 4 Conversion and validation
- Where: `pm-operator epic auto <epic_id> <word>`; `pm-operator epic auto <epic_id>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:866-868`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:883-904`
- What the code does: the mode is a free `String` with the description `"on|off"`; `payload.put("enabled",
  "on".equalsIgnoreCase(mode))` (884) turns `enable`, `true`, `yes` or a typo into `enabled: false`, and the success
  line then repeats the typed word (`Automatic for {epic}: {mode}`). With neither a word nor `--common-files` the
  payload is `{}`, the `POST` is still sent, and the line prints an empty mode.
- Expected: a value outside `on|off` and a call that names nothing are usage errors before any request.
- Why: `doc/design/terminal-client/19-actions.adoc:226` "The verb names the value, never a flip";
  `01-commands.adoc:299` exit `2` for "an unknown verb, option, or option value"; picocli 4.7.7 manual "4.8. Enum
  Types" (`picocli-manual-4.7.7.txt:2099`) "It is encouraged to use enum types for options or positional parameters
  with a limited set of valid values".
- Reach: `pm-operator epic auto e1 enable` → `AutoCommand.call()`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g01-commands-a-6
- Cluster: C1

### CC-007 · major · `project setup` and `project add` print "could not be read" for every refusal of the runtime
- Area: 5 Refusals and exit codes
- Where: `pm-operator project setup <project_id> [<step>]`, `pm-operator project add [<path>]` once the run started
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:495-500`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:297-302`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ProjectOnboardingSource.java:84`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ProjectOnboardingSource.java:108`
- What the code does: both verbs end in `catch (IOException _)` and print `project.setup.unreadable`. The source throws
  `new OperatorRefusedException("project setup", response)` for a refused link (108) and a bare `IOException` for a
  read that is not `200` (84); `OperatorRefusedException extends IOException`, so the code, cause and fix of the
  refusal are dropped. `source.choose(step)` (476) runs outside the dialogue, so a refused step always ends here; so
  does an unknown project id.
- Expected: a refusal the runtime codes is printed with the texts of its code; only a body that cannot be read is
  "unreadable".
- Why: `doc/design/terminal-client/03-dialogues.adoc:296` "A refused request is printed as a `✗` line with the text of
  its error code from the catalogue (`error.<code>.title`, `.cause`, `.fix` …), the detail the runtime sent, and the
  fix"; java-core review rule "A `catch` block that … continues with a `null` or default value".
- Reach: `pm-operator project setup nosuch`; `pm-operator project setup p1 <step the runtime refuses>`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g01-commands-a-7
- Cluster: C4

### CC-008 · major · `find` opens a project with `projects --filter <id>`, the design says `project <id>`
- Area: design against the code
- Where: `pm-operator find <text>` with a project among the matches; selecting it in a terminal
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:82-86`, `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:377`
- What the code does: `case PROJECT -> List.of(OPEN_PROJECT, OPEN_PROJECT_FILTER, id)` with `OPEN_PROJECT =
  "projects"`. The row prints that command, and the choice runs it through `PmOperator.execute` (472). The class
  comment says "no verb opens one project"; `ProjectCommand.call()` (`ProjectCommand.java:110-134`) is that verb. With
  `--filter` set, `ProjectsCommand.call()` never opens the explorer (`ProjectsCommand.java:92`) and prints a filtered
  list.
- Expected: a project match names and opens `project <id>`.
- Why: `doc/design/terminal-client/01-commands.adoc:197` "the command that opens it: a plan `plan <id>`, an epic
  `epic <id>`, … a report `reports open <id>`, and a project `project <id>`".
- Reach: `pm-operator find <part of a project id>` → `FindCommand.openWords()`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g01-commands-a-8
- Cluster: C3

### CC-009 · major · `status --watch` is accepted and does nothing
- Area: 1 Command tree / 2 Options
- Where: `pm-operator status --watch`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java:122`
- What the code does: the option is declared (`@Option(names = "--watch", description = "Watch status updates") boolean watch;`, :122-123) and read in one place only, the refusal beside `--json` (`if (json && watch)`, :132). `call()` (:130-172) prints the status once and returns 0 whether or not `watch` is set; there is no stream read as in `SystemCommand.followSystem` (`SystemCommand.java:123-140`).
- Expected: `status --watch` prints the tree again as it changes, or the option does not exist.
- Why: `doc/design/terminal-client/01-commands.adoc:102` lists `status [--project <project_id>] [--by plan|epic] [--watch] [--json]`; `doc/design/terminal-client/25-system.adoc:36`: "`--watch` prints it again as figures change, as `status --watch` does."
- Reach: `pm-operator status --watch` in a shell, runtime running: one print, exit 0.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g02-commands-b-1
- Cluster: C1

### CC-010 · major · The aspect `config ecosystems` does not exist; the steps count seven
- Area: 1 Command tree
- Where: `pm-operator config ecosystems`, `pm-operator config` (settings menu), `config consents`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:67`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1835`, `pm-api/src/main/java/de/planmarshall/api/onboarding/OnboardingAspect.java`
- What the code does: the sub-command list (:67-82) registers `language`, `harnesses`, `models`, `roles`, `credentials`, `providers`, `plan-defaults` and no `ecosystems`; `verbOf` (:141-151) maps seven aspects; the step total of a withdrawn consent is `OnboardingAspect.values().length` (:1835), and that enum of `pm-api` has seven values. `config ecosystems` therefore ends as picocli's unknown-command usage error, exit 2. The settings list (`itemsOf`, :353-386) has no rows "Diagram format" and "Kit".
- Expected: the eighth aspect is a verb, the settings list has the rows of the design, and a step is counted of eight.
- Why: `doc/design/terminal-client/01-commands.adoc:30` (`ecosystems     the toolchain families the machine works in`), `:180` ("The aspects are the eight steps of the onboarding: `language`, `ecosystems` …"); `doc/design/terminal-client/08-transcripts-later.adoc:162`, `:174`, `:175`, `:214` (`[3/8] Harnesses`).
- Reach: `pm-operator config ecosystems`. Known in the earlier ledger as CR2-260 (`.plan/archived-orchestrators/ui-improvements-2/reviews/02-second-cli-review/coverage.md:2095`); nothing in `ui-improvements-3`, `doc/plans` or `doc/implementation-watch` names it, so it is still open at this commit.
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/epic.md:121` question 5 (whether the terminal gets `kit`, still open); the earlier review holds the point as minor, "belongs to the kit": `.plan/archived-orchestrators/ui-improvements-2/reviews/02-second-cli-review/clusters.md:763` CR2-260
- Second look: reproduced
- Reader: g02-commands-b-2
- Cluster: C3

### CC-011 · major · The common options `--no-input`, `--yes`, `--consent` exist on one aspect of seven
- Area: 2 Options / 3 Mixin
- Where: `config language|models|roles|credentials|providers|plan-defaults`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1411`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1355-1371`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1411-1418`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1450-1465`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1541-1553`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1573-1596`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1656`
- What the code does: only `HarnessesCommand` declares the three (`--no-input` :1411, `{"-y", "--yes"}` :1414, `--consent` :1417). `LanguageCommand` (from :1355), `ModelsCommand` (:1450), `RolesCommand` (:1485), `CredentialsCommand` (:1541) and `ProvidersCommand` (:1573) declare none of them; `PlanDefaultsCommand` has only `@Option(names = "--yes", description = "Confirm changes")` (:1656), no `-y`, no `--no-input`. A script that calls `config providers --verify --no-input` or `config credentials --store file --yes` gets picocli's unknown-option error, exit 2, instead of exit 3 or the answered move.
- Expected: every aspect verb accepts the three common options with one spelling and one description.
- Why: `doc/design/terminal-client/01-commands.adoc:135-137` (`common:    --no-input … --yes … --consent <kind>`), `:274` ("`--yes` for a confirmation of a displayed change (`harness.confirm`, `harness.add-confirm`, the move of `config credentials`)"), `:275` ("with `--no-input` the client stops there instead"). picocli 4.7.7 manual "18.2. Mixins" (`picocli-manual-4.7.7.txt:9039`): "A mixin is a separate class with options … that you want to reuse in one or more other commands"; the module has no shared option class for these (`@Mixin` only in `PlanCommand` and `EpicCommand`).
- Reach: `pm-operator config credentials --store file --yes`.
- Same pattern, found by another reader (x1-picocli-tree, The common options `--no-input`, `--yes` and `--consent` are declared verb by verb and are missing on most `config <aspect>` verbs): Of the seven registered aspect verbs only `harnesses` declares `--no-input` and `--consent`; `--yes` is on `harnesses` and `plan-defaults` only. `language`, `models`, `roles`, `credentials` and `providers` declare none of the three, so the parser answers them as an unknown option (exit 2) before the run starts. There is no `@Unmatched` and no shared mixin that could carry them.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g02-commands-b-3, x1-picocli-tree-2
- Cluster: C1

### CC-012 · major · The modes of `cleanup` are not exclusive: a second mode is dropped silently and `--all` alone releases everything
- Area: 3 ArgGroup / 4 Validation
- Where: `pm-operator cleanup --delete --remind`, `cleanup --kept --delete`, `cleanup --all`, `cleanup --release 3 --all`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java:222`
- What the code does: `--delete`, `--remind`, `--ignore`, `--kept`, `--release`, `--all` are six independent options (:151-175) and one if-chain picks the first that is set (:222-237: `if (kept) … if (release != null || all) … if (remind) … if (ignore) … if (delete)`). Two modes given together run the earlier one of the chain without a word; `--all` without `--release` runs the release of every kept item (`executeRelease`, :294-296), and `--release 3 --all` ignores the `3`. A `--release` token that names no kept item is counted as nothing and the verb prints the released count and exits 0 (`releaseNamed`, :321-343). The one exclusion that is checked, `--exclude` without `--delete`, is printed by hand with a literal `return 2` (:211-218).
- Expected: two modes on one command line, and `--all` without `--release`, are a usage error (exit 2) before anything is sent.
- Why: `doc/design/terminal-client/01-commands.adoc:118` writes them as alternatives (`[--delete|--remind|--ignore|--exclude <item>...|--kept|--release <item>...]`), `doc/design/terminal-client/26-cleanup.adoc:21-28` as separate forms (`cleanup --release <item>... | --all [--yes]`); exit 2 is "usage: an unknown verb, option, or option value (picocli)" (`01-commands.adoc:296-297`). picocli 4.7.7 manual "8.1. Mutually Exclusive Options" (`picocli-manual-4.7.7.txt:2904`): "Annotate a field or method with @ArgGroup(exclusive = true) to create a group of mutually exclusive options"; no `@ArgGroup` exists in the module.
- Reach: `pm-operator cleanup --delete --remind` in a terminal: the reminder is set, nothing is deleted, exit 0.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g02-commands-b-4
- Cluster: C1

### CC-013 · major · The action of `web devices` is a free positional: a mistyped action lists and exits 0, and `--all` turns any action into a revoke
- Area: 1 Command tree / 4 Validation
- Where: `pm-operator web devices revok 3`, `pm-operator web devices list --all --yes`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java:314`
- What the code does: `list|rename|revoke|listener-off` are not sub-commands but the value of `@Parameters(index = "0", arity = "0..1", defaultValue = "list", …) String action` (:314-317), compared by hand (:352-360); any other word falls into the last `else` and runs `handleList`, exit 0. `isRevoke()` is `REVOKE.equalsIgnoreCase(action) || others || all` (:377-379), so `web devices list --all --yes` revokes every device; with `--others --all` together the scope is `others` (:429). The third positional is described as "New label for rename" (:323-325) and is also the shown device id of a revoke (`shownId()`, :474-476). The actions cannot appear in the generated completion or in the help's command list.
- Expected: the four actions are part of the grammar, an unknown one is a usage error (exit 2), and `--others`/`--all` are accepted with `revoke` only and not together.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:95-97` (`pm-operator web devices [list]` / `pm-operator web devices rename|revoke|listener-off ...` / "revoke --others|--all"); `doc/design/terminal-client/01-commands.adoc:296-297` (exit 2 for an unknown verb or option value). picocli 4.7.7 manual "4.8. Enum Types" (`picocli-manual-4.7.7.txt:2097-2100`): "It is encouraged to use enum types for options or positional parameters with a limited set of valid values. Not only will picocli validate the input … It also allows command line completion to suggest completion candidates".
- Reach: `pm-operator web devices list --all --yes` in a terminal: every paired device is revoked.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g02-commands-b-5
- Cluster: C1

### CC-014 · major · `web open` opens a closed listener and issues a pairing code without asking
- Area: 1 Command tree / 4 Validation
- Where: `pm-operator web open`, `pm-operator web open --pair`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java:244`
- What the code does: `OpenCommand.call()` (:238-270) runs `new EntryFlow(context).ensureLoopbackListener(runtime, port)` (:244) and, with `--pair` or when no paired browser is found, `issuePairingCode(runtime, port)` (:247-256); neither method asks (`pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java:783-850`), and the verb has no `--yes`. The pairing branch depends on `--pair` or `findPairedBrowser == null` only; that the loopback listener was closed before the call is not a condition.
- Expected: as one shell command the verb asks before it opens a closed listener or issues a code, and pairs when the listener was closed.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:304`: "when the loopback listener was closed, when the web device store holds no device paired through `web open` … or with `--pair`, the verb issues a pairing code … Opening a closed listener or issuing a code asks for confirmation when the verb runs as one shell command." `doc/adr/` (001-003) and `.plan/orchestrator/ui-improvements-3/` hold no decision against it.
- Reach: `pm-operator web open` with the web listener disabled.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g02-commands-b-6
- Cluster: C3

### CC-015 · major · Prompt keys, words and whole German texts are fixed in Java, beside the catalogue
- Area: 6 Help texts / 12 Java rules
- Where: `config` menu and `config consents`, `config documents`, `config cleanup`, `cleanup`, `roles qualify`, `credentials set`, `web devices`, `status`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:469`
- What the code does: `localizedSummary` (:469-494) tests `locale.toLowerCase(Locale.ROOT).startsWith("de")` (:471) and rewrites the runtime's English summary with string replaces (`.replace("not ready", "nicht bereit")`, :492; `germanLanguage`, :535). Prompt answers are literals: `"q"` (:248), `"k"`, `"keep"`, `"behalten"` (:1866-1867), `"b"`, `"back"`, `"zur\u00fcck"`, `"zurueck"` (:2057-2060), `"other: "` (:2143), `"HTTP "` and `"unreadable body"` (:1157, :1164); `ConfigCleanupCommand.java:290`/`:293` (`"k"`, `"d"`); `CleanupCommand.java:918-922` (decision keys `d/r/i/x/o`), `:488` (date pattern by a locale test); `RolesCommand.java:413` (`var yesKey = locale…startsWith("de") ? "j" : "y";` although `operator.key.yes` exists, `operator.en.properties:571`), `:432` (`"n"`), `:441` (`"v"`/`"q"`); `CredentialsCommand.java:379` (`"fine-grained"`); `WebCommand.java:584` (`"device " + fallbackIdx`), `:653`, `:701` (`"b"`, `"back"`); `StatusCommand.java:806` (`"epic "`), `:424` (`"all"`), `:1030-1036` (labels `runtime`, `version`, `pid`, `listener`, `socket`, `started`, `web`). `ConfigCleanupCommand.java:612` accepts `"nie"` as the option value of `--plans` and its siblings.
- Expected: keys, words and texts of a prompt come from the catalogue; an option value is one word in every language.
- Why: `doc/design/terminal-client/01-commands.adoc:264`: "Command names, options, option values, aspect names … are the same in every language; only the texts are translated … The key of a prompt is a mnemonic of its label"; `doc/specification/cli-and-security/01-cli-and-installer.adoc:188`.
- Reach: `LANG=de_DE.UTF-8 pm-operator roles qualify <role>` (the yes key is decided in Java); `pm-operator config cleanup --plans nie`.
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/epic.md:117` question 2 (who writes the words the runtime serves, among them the summaries of the setup; open) covers the summary; the fixed keys are not in the ledger
- Second look: reproduced
- Reader: g02-commands-b-8
- Cluster: C2

### CC-016 · major · Closed value sets are free strings: a wrong value is taken silently or shows a raw catalogue key
- Area: 2 Options / 4 Validation
- Where: `status --by <x>`, `system --window <x>`, `system --by <x>`, `config documents --mode <x>`, `credentials migrate <x>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java:112`, `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java:112-114`, `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java:582`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:91-93`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:340`, `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java:71-77`, `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java:296-304`, `pm-api/src/main/java/de/planmarshall/api/system/SystemWindow.java:43-53`, `pm-operator/src/main/java/de/planmarshall/operator/CompletionCommand.java:52-56`
- What the code does: `--by` of `status` is `@Nullable String by` (:112-114) and only `"epic".equalsIgnoreCase(by)` is read (:582), so `status --by epci` prints the plan grouping, exit 0. `system --window` and `--by` are strings (`SystemCommand.java:71-77`); the window is sent unchecked (:182-183) and the footer maps an unknown word to `HOUR` (`SystemWindow.fromValue`, `pm-api/src/main/java/de/planmarshall/api/system/SystemWindow.java:43-54`). `config documents --mode` is a string (`ConfigCommand.java:1955-1957`); `confirmApply` formats `DOCUMENTS_TEXT_PREFIX + wireMode` (:2016), and `MessageCatalogue.format` returns the key for a missing key, so `--mode foo` asks with `onboard.settings.documents.foo` and then sends the value (:2149). `credentials migrate <store>` is checked by hand after the operator checks, printed and ended with a literal `return 2` (`CredentialsCommand.java:812-818`).
- Expected: a value outside the listed set is refused at parsing as a usage error (exit 2) and the set is offered by completion.
- Why: `doc/design/terminal-client/01-commands.adoc:102` (`--by plan|epic`), `:108` (`--window hour|today|7d] [--by model|role`), `:296-297` ("`2` usage: an unknown verb, option, or option value (picocli)"); `doc/design/terminal-client/08-transcripts-later.adoc:245` (`--mode copy|move|ask`). picocli 4.7.7 manual "4.8. Enum Types" (`picocli-manual-4.7.7.txt:2097-2100`, quoted in CC-013).
- Reach: `pm-operator status --by epci`; `pm-operator config documents --mode foo` in a terminal.
- Same pattern, found by another reader (x1-picocli-tree, Options with a closed set of values are plain `String`s; an unknown value of `--by` and `--window` is accepted silently): No option or parameter of the module has an enum type or `completionCandidates`; the one converter is `DepthConverter` (`PlanCommand.java:155`). `status` groups by epic when `"epic".equalsIgnoreCase(by)` and by plan for every other text; `system` treats every `--by` that is not `role` as `model` and `SystemWindow.fromValue` turns an unknown window into `HOUR`; none of them reports the value. Where a hand check exists it does not end as a usage error: `completion fish` throws `OperatorRefusedException` (exit 1).
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g02-commands-b-9, x1-picocli-tree-3
- Cluster: C1

### CC-017 · major · `reports open` marks a report read that has no detail or cannot be read
- Area: 5 Refusals and exit codes (design against the code)
- Where: `pm-operator reports open <report_id>` (shell and console) on a report without a `detail`, or whose body is no report
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:437-446`
- What the code does: `openDetail` calls `markRead(safeId)` before it prints the line in both cases:
  `if (item == null) { markRead(safeId); printLine(out, locale, "operator.reports.detail_unreadable"); return 0; }` and
  `if (detail == null || detail.isBlank()) { markRead(safeId); printLine(out, locale, "operator.reports.no_detail"); return 0; }`.
  The report leaves the unread list of both clients although the operator saw nothing of it.
- Expected: both lines are printed and the report stays unread; only `reports read <report_id>` marks it.
- Why: `doc/design/terminal-client/24-reports.adoc:29`: "A report without a detail says so (`operator.reports.no_detail`),
  and so does one the client cannot read at all (`operator.reports.detail_unreadable`); both stay unread, as in the web
  app, and `reports read <report_id>` marks them read." Same in `doc/design/shared/reports.adoc:203` ("and the report
  stays unread").
- Reach: `reports open rep-0131` on any report without a detail (the design's own example `Onboarded` row has none).
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/epic.md:110` "Seen in the code" (the ledger already holds the no-detail half of this point; the unreadable half is not there)
- Second look: lowered from blocker: `ReportsCommand.java:437-440` and `:443-446` call `markRead(safeId)` before printing `operator.reports.detail_unreadable` and `operator.reports.no_detail`, reached by `reports open <report_id>` on a 200 answer (`:418-419`); `24-reports.adoc:29` and `shared/reports.adoc:203` say both stay unread. The report itself is not lost and its line was printed, only the unread mark goes, so this is a reachable defect against the design, not lost work or a false statement that leads to a wrong act.
- Reader: g03-commands-c-1
- Cluster: C4

### CC-018 · major · `reports open` refuses two details the design maps to a read verb
- Area: 1 Command tree / design against the code
- Where: `pm-operator reports open <report_id>` on a report whose detail is a task's activity or a decision below a plan or an epic
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:478-491`
- What the code does: `detailArgs` knows exactly two shapes: four segments (`/api/v1/plans|epics|projects/<id>`) and
  five segments ending in `completion`. Every other path falls to `return List.of(path);`, which `forbiddenAct` then
  refuses (the root parser has no such argument, line 559-560). `/api/v1/plans/<plan_id>/tasks/<task_id>/activity` has
  seven segments and a decision's path has six, so both are refused with `operator.reports.open_refused` and stay unread.
- Expected: the activity path runs `plan <plan_id> --activity <task_id>`, a decision's path below a plan or an epic runs that `plan` or `epic`.
- Why: `doc/design/terminal-client/24-reports.adoc:29`: "`/api/v1/plans/<plan_id>/tasks/<task_id>/activity` to
  `plan <plan_id> --activity <task_id>` … and the path of a decision below a plan or an epic to that `plan` or `epic`".
  `doc/design/shared/reports.adoc:195` lists the activity path among the paths a report carries.
- Reach: `reports open <id>` of a report about a task's worker, or about a decision of a plan.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g03-commands-c-2
- Cluster: C3

### CC-019 · major · `accept-edit entry <entry_id>` of the specification is no registered form
- Area: 1 Command tree
- Where: `pm-operator accept-edit entry <entry_id>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:59-65`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:202-208`
- What the code does: the verb registers five forms, `PlanForm`, `EpicForm`, `WorkspaceForm`, `LessonForm`,
  `EnrolmentForm`. There is no `entry` form; a pending entry record is reachable only as
  `accept-edit workspace pending/<entry_id>/entry.json --project <project_id>` (Javadoc at 202-205). `accept-edit entry x`
  ends as an unknown argument with exit `2`.
- Expected: the six forms the specification lists, or the specification's line without `entry`.
- Why: `doc/specification/cli-and-security/02-operator-channel.adoc:104`: "`pm-operator accept-edit plan <plan_id> <store>|epic
  <epic_id> <store>|workspace <store>|lesson <lesson_id>|entry <entry_id>|enrolment <project_id>`". The open verbs of
  `doc/design/terminal-client/01-commands.adoc:200` do not list it as open.
- Reach: `pm-operator accept-edit entry <entry_id>` after an integrity hold on a pending entry record.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g03-commands-c-3
- Cluster: C3

### CC-020 · major · A target opened from a chat gets a second system terminal when the chat runs in a direct verb
- Area: 10 JLine
- Where: `pm-operator answer <id>` as one shell command, `h` (chat), then `o` on a target the chat names; the same through `ActionSupport.open` from `plan chat`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:989-993`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:1818-1821`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:406-427`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java:320-333`
- What the code does: `handleInteractive` leases the terminal (`try (var lease = context.openTerminal())`) but never
  lends it (`context.useTerminal` is called in the console and the full-screen verbs only). The chat's `o` then runs
  `ActionSupport.open`, whose `runInProcess` executes a fresh `AnswerCommand`, `PlanCommand`, `EpicCommand` or
  `ProjectsCommand`; each calls `context.openTerminal()`/`createTerminal()`, which with no scope returns
  `terminalProvider.createTerminal()`: a second system terminal while the first is still open.
- Expected: the nested command draws and reads on the terminal the outer dialogue holds.
- Why: the context's own contract, `OperatorContext.java:322-326`: "a nested verb and the dialogues it opens draw and
  read on the terminal that already owns the process instead of opening a second one (which JLine falls back to a dumb
  terminal for, and which a typed `Ctrl+C` never reaches)". JLine 4.7.1 `src/TerminalBuilder.java:1135-1146`: a second
  system terminal fails `SYSTEM_TERMINAL.compareAndSet(null, t)`, is closed ("A system terminal is already running…")
  and, with `dumb(true)` as `OperatorContext.java:465-468` builds it, replaced by a dumb terminal.
- Reach: shell `pm-operator answer Q-007` → `h` → a chat line that names a target → `o`. Inside the console the terminal is lent, so the defect is the direct verb's only.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g03-commands-c-4
- Cluster: C5

### CC-021 · major · `plan cancel`, `plan abandon` and `epic cancel` without an id ask the reason and the consent, then post to an empty id
- Area: 2 Options and positional parameters / 4 Validation
- Where: `pm-operator plan cancel` (also `plan abandon`, `epic cancel`) without `<plan_id>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:46-48`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:237`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:261`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1239`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1259`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:1039`
- What the code does: the id is `@Parameters(index = "0", arity = "0..1", description = "Work item ID") @Nullable String id;`.
  `endWork` turns a missing id into `""` (`var id = options.id != null ? options.id : "";`), asks the reason and the
  consent for it, and sends `POST /api/v1/plans//cancel` (`"/api/v1/" + kind + "s/" + encodePathSegment(id) + "/" + actionVerb`).
  The operator answers two questions about no plan before the runtime's refusal arrives.
- Expected: the missing id is a usage error before anything is asked or sent.
- Why: `doc/design/terminal-client/19-actions.adoc:25-26` (`plan cancel <plan_id> …`, the id is not optional);
  `doc/design/terminal-client/01-commands.adoc:298-299` (exit `2`, usage); picocli 4.7.7 manual "10.2. Custom
  Validation" (`picocli-manual-4.7.7.txt:4485-4493`) for a check that has to be made by hand.
- Reach: `pm-operator plan cancel` in an interactive terminal; with `--reason x` the empty request is sent without any question.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g03-commands-c-6
- Cluster: C1

### CC-022 · major · A refusal with a known code never prints the detail the runtime sent
- Area: 5 Refusals and exit codes
- Where: any verb run as one shell command whose refusal reaches the execution handler, for example   `pm-operator config set <key> <value>` answered `invalid_arguments`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/RefusalRenderer.java:98-105`, `pm-operator/src/main/java/de/planmarshall/operator/RefusalRenderer.java:135-146`, `pm-operator/src/main/java/de/planmarshall/operator/RefusalRenderer.java:151-153`, `pm-operator/src/main/java/de/planmarshall/operator/RefusalRenderer.java:115-119`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:540-549`
- What the code does: `handleExecutionException` renders an `OperatorRefusedException` through
  `RefusalRenderer.render` → `linesOf` → `renderLines(locale, code, serverMessage, arguments)`. `titleLine` returns
  `GLYPH_REFUSED + ErrorTexts.title(locale, code)` as soon as `code != null` and reads `serverMessage` only for an
  unknown code; `causeLine` is `ErrorTexts.cause(locale, code)` with no argument. The message the body carried
  (parsed, capped and kept in `serverMessage`, as is `reason`) is printed nowhere for a known code. The catalogue
  texts are fixed sentences (`error.invalid_arguments.cause=A value or a field of the request does not fit what this
  act accepts.`), so the operator is not told which value.
- Expected: the three lines of a known code carry the runtime's detail beside the catalogue's texts.
- Why: `doc/design/terminal-client/03-dialogues.adoc:296`: "A refused request is printed as a `✗` line with the text
  of its error code from the catalogue (`error.<code>.title`, `.cause`, `.fix` …), the detail the runtime sent, and
  the fix (`→ …`)". `doc/specification/cli-and-security/02-operator-channel.adoc:174` relies on it ("refuses an
  invalid one with `400 invalid_arguments`, whose detail carries its findings").
- Reach: `pm-operator config set …`, `pm-operator catalogue <catalogue> set …` or any other verb that lets the
  refusal propagate; a verb that prints the detail itself (as `LanListenerOpening.conflictCause`,
  `LanListenerOpening.java:284-287`) is not affected. `RefusalRendererTest` asserts the three catalogue lines only.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g04-context-refusals-1
- Cluster: C4

### CC-023 · major · The QR code has a quiet zone of 2 modules and writes no colour sequence
- Area: design against the code (CLI Implementation, QR code)
- Where: `pm-operator web pair`, `pm-operator web enable --lan`, console `web qr`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/QrCodeRenderer.java:23`, `pm-operator/src/main/java/de/planmarshall/operator/QrCodeRenderer.java:74`, `pm-operator/src/main/java/de/planmarshall/operator/QrCodeRenderer.java:137-150`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleWebVerbs.java:216`
- What the code does: `private static final int BORDER_MODULES = 2;` is the only border, and the rows run
  `for (int y = -BORDER_MODULES; y < qr.size + BORDER_MODULES; y += step)`. `moduleCharacter` returns `█`, `▀`, `▄` or
  a blank with no colour sequence, and neither caller adds one, so a dark module is drawn in the terminal's foreground
  and a light one in its background: on a dark theme the code is light on dark.
- Expected: a quiet zone of four modules and black modules on white whatever the theme.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:225`: "rendered with Unicode half blocks, a
  quiet zone of 4 modules, forced black on white"; repeated at `:301` ("Unicode half blocks, 4-module quiet zone,
  black on white").
- Reach: `pm-operator web pair` (via `ConsoleWebVerbs.qrCode`), also `LanListenerOpening.java:225`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g04-context-refusals-2
- Cluster: C3

### CC-024 · major · The history file records an `answer` with the option it chose and with the operator's own words
- Area: 10 JLine (history)
- Where: console prompt, `answer Q-007 2`, `answer Q-007 --words "…"`, `answer WR-2 --action waive --reason "…"`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:243`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:408`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:419`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:511-514`
- What the code does: the reader is built with `variables.put(LineReader.HISTORY_FILE, historyFile)` and the prompt line is read with `reader.readLine(ascii(prompt))`; JLine adds the line as typed and saves it at once. The only filter is `DISABLE_HISTORY` inside a dialogue (`setDialogueMode`); there is no `HISTORY_IGNORE`, no own `History`, and no rewrite of an `answer` line. A line cleared with Ctrl+C is added verbatim too (`reader.getHistory().add(partial)`).
- Expected: an `answer` line reaches the history without the option, the words, the note and the reason.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:177` "the console's history of typed commands, in which an `answer` is recorded without the option it chose … it holds no answer, secret, or state of the runtime"; `doc/design/terminal-client/04-console.adoc:278` "answers of dialogues and questions, and every secret, are never written to it". JLine 4.7.1 `src/DefaultHistory.java:632-661` (`add`: only `DISABLE_HISTORY`, `HISTORY_IGNORE_SPACE`, duplicates and `HISTORY_IGNORE` keep a line out; `HISTORY_INCREMENTAL` saves it), `history.md:54`.
- Reach: `pm-operator`, then `answer Q-007 2` at the prompt; the line is in `$XDG_STATE_HOME/pm-operator/history`. No test in `PmConsoleTest` covers the rule (only `createsHistoryFile`, line 1030).
- Status: new
- Old id: none (baseline=none)
- Main run: Specification and design differ in how much of an `answer` line may be recorded (question 3 of the report). Under either reading the option, the words, the note and the reason are in the file today, and both forbid that.
- Second look: reproduced
- Reader: g05-1
- Cluster: C5

### CC-025 · major · A history file that fails its security check is written to all the same
- Area: 10 JLine (history), 12 Java rules
- Where: start of the console
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:229-234`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:243`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorStateDirectory.java:150-155`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorStateDirectory.java:150-165`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorStateDirectory.java:127-142`
- What the code does: `ensureFile(historyFile)` throws when the file is a symbolic link, no regular file, or not `0600` (and when the directory is not `0700`); the console catches it as `catch (IOException _) { // best-effort history file }` and then sets `HISTORY_FILE` to the very path that was refused. JLine appends every typed line to it.
- Expected: a history file that cannot be verified is not used (no history file for this session), and the operator is told once.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:177` "directory `0700`, files `0600`"; java-core review rule "A `catch` block that is empty, or logs and continues with a `null` or default value, so the caller receives that value as if the operation had succeeded" (`pm-dev-java/skills/java-core/SKILL.md`, Review Rules).
- Reach: `history` is a symbolic link, or has mode `0644` after a restore; `pm-operator`, then any typed line.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g05-2
- Cluster: C5

### CC-026 · major · Every line that starts with `plan`, `plans`, `projects` or `system` is run as a full-screen view
- Area: 1 dispatch, 5 exit codes, 10 JLine
- Where: console prompt, `plan chat fix-relay`, `plan pause fix-relay`, `plan cancel fix-relay`, `plan add …`, `plan fix-relay --print`, `plan fix-relay --changes`, `projects --list`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:123`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1060`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1079-1092`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1105-1107`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1826-1836`
- What the code does: `isFullScreenVerb` looks at `args[0]` only (`FULL_SCREEN_VERBS.contains(args[0])`), so a sub-verb that is a line dialogue takes the view's branch. There the notice buffer is activated (`enterFullScreen()`), so every notice that arrives during the dialogue is only counted and comes back as one "meanwhile … overview" line (`noticeBuffer.drain(locale())` uses the overview's place), not as the held notice lines. The branch also drops the verb's exit code (`PmOperator.execute(context, out, out, effective);`), so `verbInterrupted` is never set after Ctrl+C in `plan cancel`'s confirmation and the short 20 ms look for the key is used instead of the 300 ms one.
- Expected: only a line that opens a view takes the view's rule; a line dialogue of `plan`/`projects`/`system` holds its notices as every dialogue does and reports its interrupt.
- Why: `doc/design/terminal-client/04-console.adoc:170-173` "Every read the console starts is a dialogue … When the dialogue ends … the held lines are printed in the order they arrived … At most five notices are printed"; `:174` "A full-screen view keeps its own rule"; `:204-206` names the views: `plans`, `tui`, `plan <id>`, `projects`, `system`; `:277` "One `Ctrl+C` is taken by one reader".
- Reach: `pm-operator`, `plan chat fix-relay`, a decision opens while the chat is open, leave the chat: no notice line of the decision, one meanwhile line that names the overview.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g05-3
- Cluster: C5

### CC-027 · major · The number of a `needs` row is found with hand-kept option lists that miss `--words`
- Area: 4 conversion and validation, 7 one source
- Where: console prompt, `answer --words 7 Q-007` (any `answer` whose `--words` value is a number and stands before the id); `plan <n>` on a row that names no plan
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:93-95`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:759-795`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:741-756`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:179`
- What the code does: `positionalAfterOptions` skips an option's value only for the names in `ANSWER_VALUE_OPTIONS = Set.of("--note", "--reason", "--action", "--plan")`, `PLAN_VALUE_OPTIONS` and `RESOLVE_VALUE_OPTIONS`. `AnswerCommand` also has `--words` with a value, so its value is taken for the positional; a numeric one is replaced by the address of that row (`args.set(index, derived.get(1))`) or the line is refused as a stale list. The three sets repeat what picocli's model of the commands already knows (`OptionSpec.arity()`), which `ConsoleCompleter.skipOptionValues` reads. For `plan <n>` a row without a plan falls back to `NeedsListSession.idOf(item)`, the tail of the item's link, which is an epic, credential or decision id, and runs `plan <that>`.
- Expected: which token is the positional is read from the command model, so the operator's own words are never rewritten, and a row that names no plan is refused for `plan <n>`.
- Why: `doc/design/terminal-client/04-console.adoc:127` "`answer <n>`, `plan <n>` and `plan resolve <n>` take the number of a row in place of its id; a bare number is no command"; `:324` "Picocli stays the parser of verbs and options"; `doc/design/terminal-client/01-commands.adoc:150-152` (`answer <id> [<option>] [--words <text>] …`).
- Reach: `needs`, then `answer --words 7 Q-007`: with seven rows the words sent are the address of row 7; with no list the answer is refused with `operator.needs.stale.*`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g05-4
- Cluster: C5

### CC-028 · major · Ctrl+C while a verb runs without a prompt ends the whole console (staged: CR2-330, CR2-329)
- Area: 10 JLine (signals)
- Where: console, any verb while it loads or waits and no `readLine` is active
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java:465-473`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1063`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1088`
- What the code does: the terminal is built with `TerminalBuilder.builder().system(true).ffm(true).dumb(true)…build()`, without `signalHandler` or `nativeSignals(false)`. JLine then registers the JVM's default handler for `INT`. Only inside `readLine` is `INT` turned into `UserInterruptException`; when it returns the default is put back. Around `PmOperator.execute` the console installs nothing, so the signal ends the process (the shutdown hook restores the terminal; the exit code is the signal's, not `0`).
- Expected: Ctrl+C ends the running verb and the console keeps its prompt.
- Why: `doc/design/terminal-client/01-commands.adoc:286` "the console itself always exits with `0` (`exit`, `Ctrl+D`)"; `doc/design/terminal-client/03-dialogues.adoc:277` "`q` and `Ctrl+C` leave while the server works … the console reports above its prompt". JLine 4.7.1 `src/TerminalBuilder.java:384-385` (`nativeSignals = true`, `signalHandler = SIG_DFL`), `src/PosixSysTerminal.java:166-177` (`doRegisterDefaultSignal`), `src/LineReaderImpl.java:703` and `:836-846` (handler only for the read).
- Reach: `pm-operator`, a verb whose read is slow, Ctrl+C before it prints.
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-20-console-tab-history-and-help.md:70` CR2-330 (with `:69` CR2-329; located in `.plan/orchestrator/ui-improvements-3/located/cli-2-print-console-change.md:110-111`; both rated minor there)
- Second look: reproduced
- Reader: g05-5
- Cluster: none

### CC-029 · major · On a terminal without cursor control a notice is still printed above the line at once
- Area: 10 JLine (printAbove)
- Where: `TERM=dumb pm-operator`, an event arrives while the prompt reads
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1362-1373`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1497-1507`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1797-1799`
- What the code does: every line of the event thread goes through `noticeHold.offer(…, line -> printAboveIfOpen(reader, line))`, and outside a dialogue that is `reader.printAbove(ascii(line))` on every terminal. `capability.attributesEnabled()` is asked only for the bell, Tab and the history keys (lines 250-276); no path keeps a notice for the next prompt. The chat does it (`ChatStreamFollower` `immediateNotices`, line 767-769); the console does not.
- Expected: on the dumb rule a notice waits and is printed between lines, before the next prompt.
- Why: `doc/design/terminal-client/04-console.adoc:322` "*A terminal without cursor control* (`TERM=dumb` or `TERM=dumb-color` …): … notices are printed between lines, at the next prompt, never into the line being typed"; JLine 4.7.1 `src/LineReader.java:711-717` (printAbove redraws the prompt, which a dumb terminal cannot).
- Reach: `TERM=dumb pm-operator`, type half a line, a decision opens.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g05-6
- Cluster: C5

### CC-030 · major · The client resolves the working directory's project by directory name, twice and by two different rules
- Area: 8 context
- Where: `--project .` on any verb (`ProjectSelector.ofWorkingDirectory`), and `plan add` / `epic add` / `recipe run` without `--project` (`StartDialogue.execute`)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ProjectSelector.java:234`, `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:1336`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectSelector.java:231`, `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:1344-1357`
- What the code does: `matchWorkingDirectory` takes only the file name of the git top level and returns the first enrolled project whose id, display name or remote basename equals it, case ignored (`.filter(project -> matchesDirectoryName(project, name)) … .findFirst()`, lines 239-243). `StartDialogue.resolveProject` uses a second rule: the environment variable `PM_PROJECT` (line 1340, named in no design or specification file), then `Path.of("").toAbsolutePath().getFileName()` (line 1345, the JVM's directory, not `context.workingDirectory()` and not the git top level), an exact id match, then a prefix match (`name…startsWith(id…)`, lines 1352-1353), then "the only one enrolled" (line 1358).
- Expected: one resolution of the checkout path, the one the runtime applies, and a refusal `project_not_enrolled` where it resolves none.
- Why: `doc/design/terminal-client/02-levels.adoc:74`: "`--project .` is the project of the working directory by the project resolution rule … the working directory's git top-level resolves to the enrolled project it belongs to; a directory that resolves to none is refused (`project_not_enrolled`)". The rule it links (`pm-mcp-core/doc/specification/filesystem-layout/03-project-store.adoc:254`): "One rule maps a checkout path a client of the operator names … to a project (`PM-SEC-2`); no other resolver exists … the main checkout matched against the `project_root` of every enrolment file". A directory that only carries the name of a project (a second clone, a fork, a directory `pm-mcp-clients-old` by the prefix rule) is taken for it.
- Reach: `PmOperator` selection → `ProjectSelector.ofWorkingDirectory` → `matchWorkingDirectory`; `StartDialogue.run` → `execute()` line 181 → `resolveProject()`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g06-root-dialogues-1
- Cluster: C6

### CC-031 · major · `plan chat` and `epic chat` end with exit code 0 and no line after Ctrl+C
- Area: 5 refusals and exit codes / 10 JLine
- Where: `pm-operator plan chat <plan_id>` as one shell command, Ctrl+C at any prompt of the chat
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java:395`
- What the code does: `catch (StartPrompt.InterruptException _)` calls `InterruptKey.takeAfterInterrupt(…)` and returns `new Outcome(0, …)` (lines 395-400); no line is printed, while the `StartLeftException` branch below prints `operator.actions.chat.left`. The comment grounds this on the hand-off from the full-screen view, but `ActionSupport.chat` returns the same code for the shell verb (`ActionSupport.java:393`).
- Expected: `130` and the one "Left …" line when the chat is the verb of a shell command; `0` only where a view or the console opened it.
- Why: `doc/design/terminal-client/01-commands.adoc:307-308`: "`130` interrupted with `Ctrl+C` at any prompt the verb asks"; `doc/design/terminal-client/03-dialogues.adoc:43`: "`q` … or `Ctrl+C` leaves the dialogue … and says so in one line on both ways". The exception of `03-dialogues.adoc:44-46` covers "the view's other dialogues — the chat, …" only.
- Reach: `ActionSupport.chat` (`ActionSupport.java:390-394`) → `WorkChatDialogue.run` → `runDetailed`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g06-root-dialogues-3
- Cluster: C6

### CC-032 · major · `epic next` raises the scope and writes the started line from its own arithmetic; the design starts one plan over an unchanged scope
- Area: principle (README.adoc:21) / 4 options
- Where: `epic next <epic_id>` with the scope full
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/WorkActionDialogue.java:384`
- What the code does: the client picks the plan itself (`nextLaunchable`, lines 555-565: first staged row without a wait reason), sends `Map.of("raise_scope", true)` (line 384), drops the answer of `client.perform` and prints `operator.actions.result.next_started` with `running + 1` and `epic.scope() + 1` (lines 385, 425-431). The question text is `control.epic.next_raise` ("Raise to {count} at once and start it", line 406), the flags are `--raise-scope`/`--no-raise` (`ActionSupport.java:111`).
- Expected: the act `over_scope`, the flags `--over-scope`/`--no-over-scope`, the scope left as it is, and a started line that states what the runtime answered.
- Why: `doc/design/terminal-client/19-actions.adoc:216`: "it asks whether to start the plan over the full scope (`epic.start-over-scope`), which `--over-scope` answers yes and `--no-over-scope` no … The plan counts toward the scope, which stays as it is."; `:218`: "the started line then says `? of 3 at once`, never `{running}+1`"; `doc/design/terminal-client/README.adoc:21`: "The client holds no step order and no rule of its own". The wire name in `pm-api` is also `raise_scope` (`PlanActionRequest.java:43`), so design and contract disagree (question 1 of reader g06-root-dialogues in `questions-all.md`).
- Reach: `EpicCommand` `next` → `WorkActionDialogue.execute` → `next(epic)` line 369.
- Status: new
- Old id: none (baseline=none)
- Main run: Design and contract disagree here (question 5 of the report). What stands as the finding under either reading: the client writes the started line from its own arithmetic instead of from what the runtime answered.
- Second look: reproduced
- Reader: g06-root-dialogues-4
- Cluster: C6

### CC-033 · major · `StartPrompt.ask`, `askRaw` and `askInline` print the question outside the line reader that then edits the line
- Area: 10 JLine
- Where: every prompt of the start, hold, review, settings, decomposition and action dialogues on a terminal with cursor control
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java:236`, `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java:236-238`, `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java:254-256`, `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java:287-289`
- What the code does: the question is written with `out.print(…)` (lines 236, 254 and in `askInline`) and the line is then read with `reader.readLine()` or `reader.readLine("", null, (Character) null, prefill)` (lines 353-354), so JLine's `Display` holds an empty prompt and counts its columns from 0. The class knows the consequence: `readRaw` passes the prompt to the reader "so a redraw keeps it" (lines 364-365), but only `askInlineRaw` uses it. `above()` (line 202) calls `reader.printAbove` and promises that an arriving line "does not overwrite" the prompt, which holds only for a prompt the reader drew.
- Expected: the prompt text is the `prompt` argument of `LineReader.readLine(String prompt)`.
- Why: JLine 4.7.1, `library/jline-4.7.1/src/Display.java:1067-1068`: moving the cursor to column 0 of JLine's own line is `if (c0 != 0 && c1 == 0) { puts(Capability.carriage_return); }`, which is the terminal's column 0 and not the column behind the text the client printed; `library/jline-4.7.1/src/LineReaderImpl.java:930-941`: `printAbove` clears and redraws only what `Display` knows (`display.update(Collections.emptyList(), 0)` … `redisplay(false)`). `LineReader.java:633` declares `readLine(String prompt)` for the prompt.
- Reach: `WorkChatDialogue.askProposal` line 1524 (`prompt.askRaw`) while the stream listener calls `printEnded(…, true)` → `prompt.above` (lines 1051-1052) or `showNoticeNow` (line 909); any `ask` with a key that moves to the start of the line.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g06-root-dialogues-5
- Cluster: C6

### CC-034 · major · A refused adoption is dropped without a word
- Area: 5 refusals and exit codes
- Where: `epic add --adopt <epic_id>`, or a number at the adoption prompt, when the runtime refuses the act
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:1206`
- What the code does: `catch (StartApi.StartActException _) { answers.adopt = null; state = api.fetch(entryId); return OptionalInt.empty(); }` (lines 1206-1210). The refusal with its code and text is thrown away; the loop shows the offer again, and under `--no-input` the next pass ends with "needs a choice" and exit `3` (lines 1178-1181) although the option was given and refused.
- Expected: the refusal is printed with its text and fix, and a run that may not ask ends with `1`.
- Why: `doc/design/terminal-client/03-dialogues.adoc:296`: "A refused request is printed as a `✗` line with the text of its error code from the catalogue … (a verb run as one shell command exits with `1`)"; java-core review rule: "A `catch` block that is empty, or logs and continues with a `null` or default value, so the caller receives that value as if the operation had succeeded." Every other act of the dialogue lets the same exception reach `run`, which prints it (lines 174-177).
- Reach: `step()` case `EPIC_ADOPT` → `adoption()` line 1175-1177 → `adopt(answers.adopt)`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g06-root-dialogues-7
- Cluster: C6

### CC-035 · major · The entry prints "Web access on …" whatever the runtime answered to opening the listener
- Area: 5 refusals and exit codes / 12 Java
- Where: `pm-operator` without a verb
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java:790`, `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java:788-792`, `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java:662-683`, `doc/design/terminal-client/03-dialogues.adoc:296`
- What the code does: `ensureLoopbackListener` sends `PUT /api/v1/web`, ignores the response status and swallows the transport failure (`catch (IOException _) { // best-effort enable }`, lines 788-792), although it declares `throws IOException`. Its callers then print `operator.entry.web_access` (`✓ Web access on {url}`) at lines 666 and 682 and go on to issue a pairing code.
- Expected: a refused listener is shown as the runtime's refusal and no "✓" line claims the access.
- Why: `doc/design/terminal-client/05-transcripts-entry.adoc:160`: "Any other refusal of the listener is shown as the runtime's refusal"; `doc/specification/cli-and-security/01-cli-and-installer.adoc:284`: "where they refuse, the console opens without the web app and the refusal is shown"; java-core review rule on a catch that continues as if the operation had succeeded.
- Reach: `EntryFlow` onboarded path → `openWebAccess(runtime, status, out, locale, web, …)` line 662; unonboarded `w` → `openWebAccess` line 416.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g06-root-dialogues-8
- Cluster: C6

### CC-036 · major · A consent is granted by the other language's key
- Area: 5 Refusals / the design of the consent (03-dialogues)
- Where: `plan cancel <plan_id>` at `End the plan?` in English, the operator types `j`; the update-check consent (`check_updates`) of the `runtime` verbs, the operator types `m`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:472-483`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:531-539`
- What the code does: `consentAnswer` and `rememberableConsentAnswer` compare the line with literals and take no locale: `if ("y".equalsIgnoreCase(line) || "j".equalsIgnoreCase(line))` is yes, `"r"… || "m"…` is remember, in every language. The prompt and the "offered" line beside them are built from the catalogue (`operator.key.yes`, `operator.key.yes_remember`, lines 466-470), so the keys shown and the keys accepted differ. `askStateConsent` (line 926) does it right: it matches the catalogue's keys only.
- Expected: only the yes key of the interface language grants a consent; every other letter is answered with the keys offered.
- Why: `doc/design/terminal-client/03-dialogues.adoc:229` "Nothing happens on the machine until the operator typed the language's yes key (`y` in English, `j` in German; or `r`/`m` where it is offered)"; `doc/design/terminal-client/03-dialogues.adoc:53` "An input the state does not offer is answered with one line … nothing is sent."
- Reach: `WorkActionDialogue.java:282` and `:347`, `ActionSupport.java:371`, `CleanupCommand.java:385` and `:1227`, `WorkChatDialogue.java:574` call `askConsent()`; `RuntimeCommand.java:486` calls `askRememberableConsent()`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g07-1
- Cluster: C6

### CC-037 · major · A state answered in the other client ends the dialogue with a refusal
- Area: 5 Refusals / design 03-dialogues, Interruption and Resume
- Where: console onboarding (`pm-operator`, guided path) or `config <aspect>`: the prompt of a state stands, the web app answers the same state, the operator then answers in the terminal
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:599-601`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/OnboardingSource.java:108-110`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java:390-392`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ProjectOnboardingSource.java:107-109`
- What the code does: `answerAndSend` calls `source.choose(...)` and has no handling of a refusal; every source turns a status other than 200 into an `OperatorRefusedException`, which leaves `run()`. The callers print it as a refusal and end the dialogue (`EntryFlow.java:618-620`, `ConfigAspectRun.java:241-244`). Nothing in the three packages names `already_answered` or `act_not_available`, and the prompt blocks in `readLine` without following the event stream.
- Expected: a link refused because the state moved on is followed by the new state, not by an error; a state changed while the prompt waits is announced and drawn.
- Why: `doc/design/terminal-client/03-dialogues.adoc:290` "A link sent for a state that has moved on is refused by the runtime (`already_answered` … `act_not_available` …), and the client prints the new state instead of an error." and the same line: "it prints `Answered in the web app: <answer>` and the new state; the typed but unsent input is dropped."
- Reach: `EntryFlow.runOnboardingDialogue` (`EntryFlow.java:608-614`), `PmConsole.runOnboarding`, `ConfigAspectRun.runWith` (`ConfigAspectRun.java:223-225`).
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g07-2
- Cluster: C6

### CC-038 · major · A refused read of the state is printed as "could not be loaded", without the runtime's code
- Area: 5 Refusals
- Where: console onboarding and `project setup <id>` when `GET /api/v1/onboarding/state` (or the project's setup) answers anything but 200, also on every re-read of a working wait
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/OnboardingSource.java:87-90`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ProjectOnboardingSource.java:82-85`
- What the code does: `fetch()` throws `new IOException("the onboarding state answered HTTP " + response.status())` and drops the body. The callers have a branch for a plain `IOException` that prints one fixed line (`EntryFlow.java:621-622`: `onboard.error.no_state`, "The onboarding state could not be loaded."). The third source does the same read as a refusal: `AspectRunSource.java:348-350` throws `new OperatorRefusedException("the onboarding state", response)`.
- Expected: a refused read prints the title, cause and fix of its error code, as a refused answer does.
- Why: `doc/design/terminal-client/03-dialogues.adoc:296` "A refused request is printed as a `✗` line with the text of its error code from the catalogue (`error.<code>.title`, `.cause`, `.fix` …), the detail the runtime sent, and the fix (`→ …`)".
- Reach: `StateDialogue.run()` line 407 (`source.fetch()`) and `fetchInterruptibly` line 571, from `EntryFlow.java:614` and `ProjectCommand.java:472-483`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g07-3
- Cluster: C6

### CC-039 · major · The menu of a held epic and of a failed landing offers acts from a table of the client
- Area: the principle of the design (no rule of its own) / 19-actions
- Where: `plans` (full-screen overview), `a` on the row of a held epic, or on a failed alongside landing of a project
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java:187-220`, `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java:147-157`, `doc/design/terminal-client/19-actions.adoc:351-360`, `doc/design/terminal-client/19-actions.adoc:354-360`
- What the code does: for an epic the acts are chosen by `switch (holdKind)`: `"condition"` always adds `retry`, `grant`, `add_credential` and `raise_budget` together, `"integrity_hold"` adds `retry` and `accept`, `"stalled"` adds `recycle`, every kind ends with `cancel_epic`. For a landing `retry` and `show_pr` are always added and `give_up_removal` whenever the kind is `landing_failed`. A plan's menu reads the acts from the hold record (`addHoldActs`, line 173-185); the epic's and the landing's do not. The class comment says the opposite of the epic path: "the acts of a hold … are taken from the hold record, so a hold that clears or gains an act changes the menu without a new client release" (lines 32-34).
- Expected: the menu offers the acts the runtime names for this hold, as it does for a plan: one act of a condition (the one it names), no retry on an integrity hold, "give up the removal" only for a move's removal.
- Why: `doc/design/terminal-client/README.adoc:21` "The client holds no step order and no rule of its own: it renders the state the runtime reports, offers its links"; `doc/design/terminal-client/19-actions.adoc:92` "*What it offers* follows the state, from the runtime"; `doc/design/terminal-client/19-actions.adoc:342` condition: "the act it names"; `:345` integrity hold: `i) accept the change…   x) abort the plan…` (no retry); `:354-360` the four landing kinds with different acts.
- Reach: `OverviewFullScreenApp.java:1542` (`ActionMenus.epic`) and `:1564` (`ActionMenus.landing`).
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g07-4
- Cluster: C6

### CC-040 · major · `--no-input` stops at a server state as if a choice were missing
- Area: 10 (non-interactive run) / design 03-dialogues, Without Prompts
- Where: `pm-operator config harnesses --consent scan_harnesses --no-input` when the runtime reports the link-less state of the scan; any `project add`/`project setup` run with `--no-input` at a link-less state
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java:220-224`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java:237-251`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:518-521`
- What the code does: `advance` asks `answerFor` for every state that is not final; a state without links has no primary link, so the answer is `null` and `if (flags.noInput()) throw new StartPrompt.MissingInputException(current.stateId(), noInputNeed(current), null)` with the need `"a choice"`. `awaitWorking` does the same for a prompt under `--no-input`. The run ends with exit code 3 and `Needs a choice: a choice` at a state that asks nothing. The test `DialogueSafetyTest.java:196` pins this ("the working wait exits under --no-input without opening a JLine terminal"), so it is deliberate; the condition is that the runtime serves a link-less state to this client, which the class comment of `StateDialogue` (lines 58-59) takes as given.
- Expected: a server state is waited for without a terminal and the run stops at the first choice state the arguments do not answer.
- Why: `doc/design/terminal-client/03-dialogues.adoc:301` "`--no-input` never asks: a choice state answered by the arguments is passed, the first one that is not ends the run with exit code `3`"; the transcript `doc/design/terminal-client/08-transcripts-later.adoc:46-54` passes `Looking for harnesses: 3 found` and stops at `Harnesses · Enrol 3 harnesses`.
- Reach: `ConfigAspectRun.java:206-210` builds the source with `answers.noInput()`; `ConfigAspectRun.java:228-236` prints the stop.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g07-5
- Cluster: C6

### CC-041 · major · `--no-input` names an option that does not exist
- Area: 6 Texts / design 03-dialogues, Without Prompts
- Where: `pm-operator config harnesses --consent scan_harnesses --no-icons --no-input` stopped at a choice state such as `harness.choose`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java:242-249`
- What the code does: for a state with a primary link that is no confirmation the need is `return "--" + primary.id();`. The primary links of the onboarding are `set`, `choose`, `check`, `continue`, `accept`, `done` (the mock's scenario `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`), so the line reads `Needs a choice: --check`, and the verb has no such option. Line 244 also answers `--yes` whenever `flags.confirm()` is set, that is when `--yes` was given already and did not answer the state.
- Expected: the line names the option of the verb that answers the state (`--landing pull-request|main|files`), or says that the state has none.
- Why: `doc/design/terminal-client/03-dialogues.adoc:301` "its state printed and one line naming the option that answers it (`Needs a choice: --landing pull-request|main|files`)".
- Reach: `ConfigAspectRun.java:233-234` prints `missing.need()` into `operator.config.needs_choice`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g07-6
- Cluster: C6

### CC-042 · major · `q` does not leave while the server works, and what was typed answers the next state
- Area: 10 JLine / design 03-dialogues, Waiting
- Where: console onboarding at a server state (the harness scan, a model at work), the operator types `q` and `Enter`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:1082-1092`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:515-554`
- What the code does: the wait polls `terminalCancelState`, which knows three results: nothing, end of input, and `key == 3`. Any other key is peeked and left in the reader ("typed-ahead input stays available to the next prompt", line 1024-1025), so `q` is not read as leave, and because `peek` returns the same first character on every poll nothing behind it is seen either. When the state needs the operator, the line typed during the wait is the answer of the new prompt: `q` leaves there, an `Enter` takes the primary link of a state the operator has not seen. The progress line (`showProgress`, line 616-625) offers no leave key.
- Expected: `q` (German `v`) leaves the wait as `Ctrl+C` does, and input typed before a state was printed does not answer it.
- Why: `doc/design/terminal-client/03-dialogues.adoc:277` "`q` and `Ctrl+C` leave while the server works; the work continues in the runtime"; `:274` `q) leave: the advice continues`; `:290` "the typed but unsent input is dropped" (for a state that changed under the prompt).
- Reach: `StateDialogue.run()` line 432 from `EntryFlow.java:614`, `PmConsole.runOnboarding`, `ConfigAspectRun.java:225`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g07-7
- Cluster: C6

### CC-043 · major · By reading: one Ctrl+Z runs the suspend twice on the system terminal, so that after `fg` the process stops again
- Area: 10 JLine
- Where: any full-screen view (`plans`, `plan <id>`, `projects`, `system`, console `plans`), key `Ctrl+Z`, also at the filter bar
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:331`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:396-405`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:429-442`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:451-458`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java:465-473`
- What the code does: The driver handles Ctrl+Z on two paths. It registers `terminal.handle(Terminal.Signal.TSTP, _ -> suspendOnSignal())` (331), and its loop also acts on the byte: `if (peeked == 26) { ... leaveForSuspend(); suspender.run(); resumeAfterSuspend(); }` (396-404; the filter does the same at 451-457). On JLine 4.7.1 the raw mode clears `ISIG`, and a system terminal then raises the signal in software **and passes the byte on**: "The byte is passed through after raising the signal". So one key first runs `suspendOnSignal()` on JLine's input thread (stop, `fg`, resume), and then the loop reads the same `0x1a` and suspends a second time. The second path's own `/bin/kill -TSTP` is caught by the handler that 438 installed again, so `suspendOnSignal()` runs a third leave on the signal thread while the loop thread already runs `resumeAfterSuspend()` (enter raw mode, alternate screen, hide cursor) with nothing ordering the two.
- Expected: one Ctrl+Z stops the process once, and `fg` shows the view again.
- Why: `doc/design/terminal-client/03-dialogues.adoc:50` "`Ctrl+Z` restores the terminal before it suspends and `fg` enters the view again and redraws it." JLine 4.7.1: `library/jline-4.7.1/src/AbstractTerminal.java:290-295` (`enterRawMode` clears `ISIG`), `src/TerminalBuilder.java:183-195` (`org.jline.terminal.softwareSignals`, default `true`), `src/AbstractUnixSysTerminal.java:102-106` (the FFM system terminal wraps stdin), `src/SignalInterceptingInputStream.java:21-23, 41-47, 74-83` (raises `TSTP` for `VSUSP`, then returns the byte), `src/AbstractTerminal.java:230-240` (`raise` calls the handler on the calling thread).
- Reach: `pm-operator plans` on a real terminal, `Ctrl+Z`, `fg`. Not covered by a test: `TuiInputTest:162-193` and `TuiScreenDriverTest:270-290` type `\u001a` into an `ExternalTerminal` (no interception) and replace the suspender. The ledger holds it as a hypothesis only (`.plan/archived-orchestrators/ui-improvements-2/landings/PLAN-22.md:45` "A char-26 Ctrl+Z on a real tty may race with the SIGTSTP path"; `landings/PLAN-42.md:16` "not tried: `Ctrl+Z`").
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g08-tui-1
- Cluster: C7

### CC-044 · major · By reading: an escape sequence the key map does not know is not swallowed, its tail is replayed as keys of the level
- Area: 11 full-screen views (keys)
- Where: the overview root of `plans`, keys `Delete`, `Insert`, `F5`..`F12`, `Shift+↑`/`Ctrl+↑`; every level for `F3`, `F4`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:536-539`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:792-811`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java:724-732`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java:718-719`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3470-3487`
- What the code does: `keyMap()` binds seven terminfo capabilities, the registry's triggers and `Esc`+letter (`IGNORE`); every other sequence is unbound. `reader.readBinding(keyMap, null, false)` (536) then resolves an unbound sequence by JLine's rule: the first character is dropped and the rest stays in the buffer or is pushed back as input. `Delete` sends `ESC [ 3 ~`: `ESC` and `[` are dropped, `3~` matches the binding of `3` (`DIGIT_3`) with one character remaining, and the handler runs `handleDigit(3)`, which from 120 columns calls `openNeedsItemAct(item)` for need row 3. `Insert` (`ESC [ 2 ~`) gives `DIGIT_2`, `F5` (`ESC [ 1 5 ~`) `DIGIT_1` and then `DIGIT_5`, `Shift+↑` (`ESC [ 1 ; 2 A`) `DIGIT_1` and `DIGIT_2`. `F4` (`ESC O S`) and `F3` (`ESC O R`) match `Esc`+`O` (`IGNORE`) and push `S`/`R` back; the loop polls `terminal.reader().peek(...)` (363), not the binding reader, so the pushed-back `S` (system level) or `R` (reports) fires with the next key the operator presses.
- Expected: a key the level does not bind does nothing, as `Alt+letter` already does and as the filter bar already does with `consumeEscapeSequence()` (500-511).
- Why: `doc/design/terminal-client/15-overview.adoc:310-311` "a key applies on the listed levels and nowhere else"; `doc/design/terminal-client/03-dialogues.adoc:49-50` "`Alt+letter` is read as one key and never pops a level first". JLine 4.7.1 `library/jline-4.7.1/src/BindingReader.java:115-166` (`readBinding`: `runMacro(opBuffer.substring(...))` at 130 for a binding with remaining characters, the drop of the first code point at 144-151), `src/KeyMap.java:508-530` (`getBound`: `remaining[0] = keySeq.length() - 1` for a shorter binding), `src/BindingReader.java:336-338` (`runMacro` pushes back).
- Reach: `pm-operator plans` at 120 columns or more with three items under _Needs you_, press `Delete`: the act of the third need row starts. Derived by tracing the two library methods; no test types an unbound sequence at a level (searched `pm-operator/src/test/java/de/planmarshall/operator/tui` and `.../overview`).
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g08-tui-2
- Cluster: C7

### CC-045 · major · The full-screen view reads only the first page of what waits and counts all pages
- Area: correctness of what the app computes (11 full-screen views)
- Where: `pm plans` (and `pm`, console `plans`) on a machine with more needs than one page of the runtime
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:663-677`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1241`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:305-308`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:291-300`
- What the code does: `fetchNeedsOperator` sends one `HttpRequest.get(MachineApiPaths.NEEDS_OPERATOR)` and keeps that
  page; no code of the view asks for `?page=2`. The band heading and the header count use `needsOperator.total()` (all
  pages), the rows, the numbered acts, `N more` and the band level use `needsOperator.items()` (page 1). The printed tree
  of the same command pages (`fetchNeeds`: "Reads every page of what waits, so a document is never a silent cut of one
  page"). `seedNeedsNotices` (`:652-661`) seeds the meanwhile rule from page 1 only as well.
- Expected: every item the count names is reachable in the view, or the view says that more are not loaded.
- Why: `doc/design/shared/needs-and-find.adoc:54`: "The end of the loaded pages is one step (`Show more`), never a silent
  cut. The count beside the entry says the total, so a partial list never claims to be all of it."
- Reach: `pm plans` with 21 or more needs against the mock (`MockRuntimeEngine.NEEDS_PAGE_SIZE = 20`,
  `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java:1017`); the band says e.g. 25 and
  holds 20 rows, `Enter` on `N more` opens a level of 20.
- Same pattern, weaker: the reports level reads `/api/v1/reports` once (`:815-821`, `:2527-2535`) and shows
  `unreadCount` of all pages over the first page's rows; unlike ended work (`checkEndedPagination`, `:5133-5155`) it never
  reads an older page while the operator scrolls.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g09-overview-app-1
- Cluster: C7

### CC-046 · major · The abandon confirmation offers `j) ja` in German and accepts only `y`/`yes`
- Area: 6 help and texts / 4 validation written by hand
- Where: `LANG=de_DE.UTF-8 pm projects`, a row that is being added, key `x` (or `Enter`, menu entry abandon), answer `j`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:5073-5076`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:5111-5113`, `pm-api/src/main/resources/messages/operator.de.properties:775`, `pm-operator/src/main/java/de/planmarshall/operator/Answers.java:31-33`
- What the code does: the prompt is built with `operator.actions.yes_no`, which is `j) ja   n) nein` in German. `askYes`
  then tests `"y".equalsIgnoreCase(answer.trim()) || "yes".equalsIgnoreCase(answer.trim())`. `j` and `ja` return `false`,
  the onboarding is not abandoned, and no line says why. Every other dialogue uses `Answers.isYes` (`y`, `j`, `yes`, `ja`).
- Expected: the answer the prompt offers is the answer the confirmation accepts, in both languages.
- Why: the catalogue text is the contract of the prompt (`operator.de.properties:775`); `Answers.isYes` Javadoc: "`true`
  for yes in either language". A second yes-parser written by hand beside it is the duplication of area 3/4.
- Reach: as under Where; the `x` binding is `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java:958`.
- Status: new
- Old id: none (baseline=none)
- Main run: The rule in the design: `doc/design/terminal-client/03-dialogues.adoc:229`, the consent is answered with the language's yes key.
- Second look: reproduced
- Reader: g09-overview-app-2
- Cluster: C2

### CC-047 · major · From the `projects` root the header never carries the counts
- Area: 11 full-screen views (a number the app computes itself)
- Where: `pm projects` (root explorer), and every level opened from it (`Enter` running work, a plan, `S`, `R`)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:542-547`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1183-1194`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1237-1240`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1775-1778`
- What the code does: with `initialSelection.explorer()` `loadInitialData` returns after `showExplorerRoot`,
  `openActionsOf` and `fetchUnreadReports`; `cachedProjects`, `cachedDetails`, `cachedNeedsOperator` and
  `currentOverviewLevel` stay empty. `buildScreen` takes the counts from `overviewHeaderCounts(currentOverviewLevel.get())`,
  which answers `{0, 0, 0}` for `null`, and a count of 0 is left out. `readHeaderAgain` rebuilds the model only
  `if (cached != null && currentOverviewLevel.get() != null)`, and `refreshActiveLevels` on `PROJECTS` calls
  `refreshExplorer` alone. Only `followWorkToOverview` (`:4614-4623`) ever sets a model there, from empty caches.
- Expected: the counts of what needs the operator, runs and is paused stand in the header of the explorer and of the
  levels opened from it.
- Why: `doc/design/terminal-client/15-overview.adoc:43`: "At its right end stand the counts on every level";
  `doc/design/terminal-client/17-projects.adoc:48` shows `plan-marshall  Projects … !18 3 d 4 h  ▶3  ‖2`.
- Reach: `pm projects` on a machine with running work or needs.
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/located/cli-2-print-console-change.md:43` CR2-168 and `.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-16-overview-and-plan-page.md:36` CR2-168 (rated minor there; both in the main checkout, the worktree's ledger has no `located/`)
- Second look: reproduced
- Reader: g09-overview-app-3
- Cluster: none

### CC-048 · major · `Enter` on a node that waits leaves the view and prints the questions instead of opening the decision
- Area: design against the code (11)
- Where: `pm plan <id>` or `plans` → a plan → `Enter` on a node that waits for the operator
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:533-539`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3803-3807`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3203-3221`
- What the code does: `planOpenSelected` stores `pendingAnswerPlanId` and returns `false`, which ends the whole view;
  `openPendingDecision` then runs `PmOperator.execute(context, out, out, "questions", OPTION_PLAN, plan)`. The operator
  gets a list and has to type `answer <id>`. The same wait opened with `!` on the same level (`openPlanWaitAct`) runs
  `answer <decision> --plan <plan>` as a dialogue and returns to the view.
- Expected: `Enter` opens the decision itself.
- Why: `doc/design/terminal-client/16-plan-view.adoc:63`: "on a node that waits for the operator it leaves the view and
  opens the decision, as `answer` does".
- Reach: `pm plan <plan>` on a plan with an open decision, select the waiting node, `Enter`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g09-overview-app-6
- Cluster: C7

### CC-049 · major · Nine keys end in silence when the runtime refuses or cannot be reached
- Area: 5 refusals / 11 full-screen views
- Where: `E` (any level), `Enter` on a task (plan view), `c` (ended plan), `e` and `p` (plan view), `o` on a need of an   epic, `Enter` on an overview row, scrolling ended work to its end
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:898-915`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3796-3800`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3950-3953`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3963-3965`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:4090-4107`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:4210-4214`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3325-3329`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:4198-4202`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3620-3623`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3717-3728`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:5126-5131`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:5141-5153`
- What the code does: each of these reads the runtime on a key and, on a status other than 200 or an `IOException`,
  returns without setting `statusMessage`. The screen stays as it was. Sibling paths of the same class do name the
  refusal (`openProject` `:891-893`, `drillDownWorkItem` `:4238-4246`, `openEndedSelected` `:3839-3847`,
  `planOpenChanges` `:3977-3981`).
- Expected: a key whose read is refused or unanswered leaves the refusal in the status row.
- Why: the class's own contract at `:869-870` ("puts the refusal on the status line, so the key that asked for the
  project never ends in silence"); `doc/design/terminal-client/15-overview.adoc:53` reserves the status row for "a
  refusal, a disabled reason".
- Reach: `pm plans`, select a plan of a project, `E`, while the runtime answers `/api/v1/projects/<id>/ended?page=1` with
  403/404/500 or is stopped.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g09-overview-app-7
- Cluster: C7

### CC-050 · major · "Ended today" calls every plan that was not merged "failed"
- Area: 6 texts, correctness of what a level computes
- Where: `plans`, the band _Ended today_ of the overview root, a plan that ended today as `no_change`, `cancelled`,   `handed_back`, `returned`, `abandoned`, `released` or `aborted`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:597-603`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:613-621`, `pm-api/src/main/resources/messages/overview.en.properties:145-146`
- What the code does: `isShipped` knows three words (`case "merged", "completed", "shipped" -> true; default -> false`),
  and the row takes one of two texts from it: `shipped ? "operator.overview.ended.shipped" : "operator.overview.ended.failed"`
  (`shipped {time}` / `failed {time}`). Every other outcome of the closed list is drawn as `failed 01:27`. The same
  item in the ended-work level gets its own word through `overview.ended.outcome` (`EndedWorkLevel.java:189-199`).
- Expected: the row names the plan's outcome with the word of the catalogue, as the ended-work level does.
- Why: `doc/design/terminal-client/15-overview.adoc:51` "plans that ended today … read their outcome, when they ended,
  their pull request and how long they ran: `merged 01:27 · #398 · ran 4 h 22 min`"; the outcomes are the eight of
  `doc/design/terminal-client/15-overview.adoc:742`.
- Reach: `pm-operator plans` (or `plans` in the console) on a day on which a plan was cancelled or ended without a
  change.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g10-levels-1
- Cluster: C8

### CC-051 · major · "Ended today" is ordered by project, not by the time of the end
- Area: correctness of what a level computes (an order)
- Where: `plans`, band _Ended today_, two or more projects with plans that ended today
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:575-587`
- What the code does: `endedToday` walks `for (var page : endedPages)` and inside it `for (var item : page.items())`
  and appends each row; there is one page per project. The rows of the first project stand before those of the
  second, whatever their `endedAt`. Nothing sorts them, and the band's count is `ended.size()` of the first pages
  only (`:320-323`), so a project with more than one page of plans ended today is counted short.
- Expected: the band lists the plans that ended today with the last one first, across projects.
- Why: `doc/design/terminal-client/15-overview.adoc:51` "plans that ended today, the last one first, from the
  ended-work API".
- Reach: `pm-operator plans` with two enrolled projects that each ended a plan today.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: g10-levels-2
- Cluster: C8

### CC-052 · major · The console's completer offers `plan` and `epic` as the values of `system --by`
- Area: 7 Completion
- Where: console, `system --by ` then Tab
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:98-100`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:227-236`, `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java:75`
- What the code does: Verbs, sub-verbs and options come from the `CommandSpec` (`root.getSubcommands()`, `spec.getCommandSpec().options()`), but option values come from a list of the completer's own: `if ("--by".equals(optionName))` adds `plan` and `epic` whatever the verb is. `system --by` takes `model|role` ("Group metrics by model or role"). The branch that would read the model, `option.completionCandidates()` (`ConsoleCompleter.java:241`), never yields anything, because no option declares candidates.
- Expected: The values offered for an option are the ones that option of that verb accepts.
- Why: `doc/design/terminal-client/04-console.adoc:324` "completion of verbs and options is computed from picocli's model of the commands"; `doc/design/terminal-client/01-commands.adoc:108` `system … [--by model|role]`.
- Reach: console, `system --by ` + Tab offers `plan`/`epic`; the accepted `system --by plan` is then shown grouped by model without a word (CC-016).
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/located/cli-2-print-console-change.md:66` 318; `.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-20-console-tab-history-and-help.md:25` CR2-318 (rated minor there)
- Second look: reproduced
- Reader: x1-picocli-tree-4
- Cluster: none

### CC-053 · major · Every usage error but an unknown verb, option or argument is printed in picocli's English
- Area: 5 Refusals and exit codes (6 Help and usage texts)
- Where: `pm-operator plan pause` (no `<plan_id>`), `pm-operator needs --page x`, `pm-operator web enable --port abc`, `pm-operator plan resolve P-1 H-1` (no `--act`), `pm-operator status --by` (no value)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:461-475`, `pm-api/src/main/resources/messages/operator.en.properties:1031-1036`
- What the code does: `handleParameterException` builds a catalogue text only for an `UnmatchedArgumentException` with an unmatched token; for every other `ParameterException` it prints `TerminalSanitizer.sanitizeLine(ex.getMessage())`. The catalogue has six keys (`operator.cli[.console].unknown_verb|unknown_option|unknown_argument`) and none for a missing parameter, a missing required option, a missing option value or a value that does not convert, so those sentences are picocli's own ("Missing required parameter: …", "Invalid value for option …") in every interface language, without the `→ … --help lists them` hint of the three others.
- Expected: A usage error is a catalogue text in the interface language, whatever its kind.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:188` (texts from the catalogue in the interface language); `doc/design/terminal-client/01-commands.adoc:258` "A usage error … is human text and exits `2`".
- Reach: interface language `de`, `pm-operator plan pause`.
- Same pattern, found by another reader (g01-commands-a, Usage errors of picocli itself are printed in English, without the hint the three catalogue texts carry): only an `UnmatchedArgumentException` is worded from the catalogue (`operator.cli.unknown_*`).   Every other `ParameterException` prints `ex.getMessage()` (467), picocli's English sentence, and no line that names   `--help`.
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/located/cli-1-choices-decisions-words.md:85` 303 ("PmOperator:467 prints picocli's English") and `:138`; `.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-15-printed-output-and-refusals.md:90` CR2-303 (rated minor there)
- Main run: Reader g01 rated its copy of this point minor; the second look of this claim reproduced it as major, and so it stands.
- Second look: reproduced
- Reader: x1-picocli-tree-8, g01-commands-a-20
- Cluster: none

### CC-054 · major · The test that the console's terminal is never built on the JNI provider builds its own terminal and reads no production code
- Area: tests (10 JLine)
- Where: `pm-operator` with a terminal (`OperatorContext.defaultTerminal`), any interactive verb or the console
- Evidence: `pm-operator/src/test/java/de/planmarshall/operator/transcript/NativeMeasurementsIT.java:125-134`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java:465-473`
- What the code does: the test is named "the terminal the console reads from is built on the FFM provider, never
  the JNI one". It does not ask the client for its terminal: it writes its own builder chain,
  `TerminalBuilder.builder().system(false).ffm(true).dumb(true).streams(InputStream.nullInputStream(), OutputStream.nullOutputStream()).build()`
  (line 128), and asserts `assertFalse(name.toLowerCase(Locale.ROOT).contains("jni"), …)` on the class name of that
  terminal (line 131). The production chain in `OperatorContext.java:465-473` (`.system(true).ffm(true).dumb(true)…`)
  is never called by it. With `system(false)` JLine takes the non-system branch and asks the provider for
  `newTerminal`, and the FFM provider answers `new PosixPtyTerminal(...)`: a class of `org.jline.terminal.impl`
  whose name carries no provider name at all.
- Expected: the assertion fails when the client's own terminal is built on another provider than FFM (or `exec`).
- Why: holds for any production code because the value asserted is built by the test itself; removing `.ffm(true)`
  from `OperatorContext.java:467` or adding a JNI provider leaves it green. JLine 4.7.1
  `src/TerminalBuilder.java:1186-1201` (non-system branch calls `prov.newTerminal`), `src/FfmTerminalProvider.java:132-134`
  (`return new PosixPtyTerminal(`). The behaviour is agreed: `doc/design/terminal-client/04-console.adoc:319`
  "Terminal access: through the Foreign Function & Memory API (`ffm`), and through `stty` (`exec`) where that fails;
  the JNI provider, which unpacks a native library at runtime, is not used." What a JNI-built terminal's class is
  named was not read (the JNI provider's source is not in `$OUT/library`); the finding does not depend on it. The
  exclusion of `jline-native` in `pm-operator/pom.xml:40-67` is a second guard of the same aim and was not judged.
- Reach: `./mvnw verify -Pintegration-tests` runs the test (it has no native assumption); the behaviour it stands
  for is reached by `pm-operator` on a terminal through `OperatorContext.java:465`.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced
- Reader: x2-tests-1
- Cluster: C10

## Findings: minor

### CC-055 · minor · `epic instruct --action <unknown>` ends in an untranslated exception text and exit 1
- Area: 4 Conversion and validation
- Where: `pm-operator epic instruct <epic_id> --instruction <text> --action <word>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java:183-185`, `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java:222-227`, `pm-api/src/main/java/de/planmarshall/api/decomposition/InstructAction.java:60`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:551-558`
- What the code does: `--action` is a `String`; `parseAction` calls `InstructAction.fromWire(value)`, which throws
  `IllegalArgumentException("Unknown instruct action: " + value)`. No converter and no `ParameterException` is
  involved, so the execution handler's last branch prints `instruct: Unknown instruct action: <word>` and returns `1`,
  in English in every interface language.
- Expected: an unknown value of a closed set is a usage error (exit `2`) in the catalogue's text.
- Why: `doc/design/terminal-client/01-commands.adoc:299` "`2` usage: an unknown verb, option, or option value
  (picocli)"; `doc/specification/cli-and-security/01-cli-and-installer.adoc:188` "`pm-operator` renders its texts from the message catalogue of `pm-api`"; picocli 4.7.7
  manual "10.2. Custom Validation" (`picocli-manual-4.7.7.txt:4489`) "throw a ParameterException when validation
  fails".
- Reach: `pm-operator epic instruct e1 --instruction x --action replace` → `InstructCommand.call()`.
- Status: new
- Old id: none (baseline=none)
- Second look: lowered from major: the facts hold: `--action` is a `String` (`DecomposeCommand.java:183-185`), `parseAction` (`:222-227`) calls `InstructAction.fromWire`, whose `IllegalArgumentException` (`InstructAction.java:57-60`) falls to the last branch of `handleExecutionException` (`PmOperator.java:551-558`), which prints `instruct: Unknown instruct action: <word>` and returns 1. Nothing is sent, and the line says what is wrong, so nobody is misled and no detour is needed: an English text and exit 1 in place of 2.
- Reader: g01-commands-a-9
- Cluster: C1

### CC-056 · minor · Closed value sets are free strings: the completion script cannot complete them
- Area: 7 Completion / 4 Conversion
- Where: `pm-operator completion bash|zsh`, then `pm-operator completion <TAB>`, `… catalogue <c> <TAB>`,   `… plans --by <TAB>`, `… epic instruct e --action <TAB>`, `… epic auto e <TAB>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/CompletionCommand.java:39-40`, `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java:82-83`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:91-93`, `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java:183-185`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:866-868`, `pm-operator/src/main/java/de/planmarshall/operator/CompletionCommand.java:57-58`, `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java:314`, `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java:82`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1640-1656`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1955`
- What the code does: each of these is a `String` without `completionCandidates`; the values live in the
  description's literal (`"edit, add, or rewrite"`, `"on|off"`, `"'plan' or 'epic'"`) and in a hand-written check.
  `AutoComplete.bash` (`CompletionCommand.java:58`) generates from the model and has no values to offer.
- Expected: the fixed values are part of the command model, so the script completes them.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:54` "prints a static completion script generated from picocli's command model at run time; it completes
  verbs, options and fixed values"; picocli 4.7.7 manual "4.8. Enum Types" (`picocli-manual-4.7.7.txt:2099-2100`)
  "it allows command line completion to suggest completion candidates for the values of this option".
- Reach: the generated script; not run here, concluded from the model the generator reads.
- Same pattern, found by another reader (x1-picocli-tree, The generated shell completion completes no fixed value): The script is `AutoComplete.bash("pm-operator", root)` over the same model as the parser, which is right. The model, however, names no value set: `<shell>`, the action of `web devices` and of `catalogue`, `--by`, `--window`, `--landing`, `--method`, `--asking`, `--posture`, `--mode`, `--store`, `--action`, `epic auto on|off` and `credentials migrate <store>` are all `String` without `completionCandidates`; their values stand only in the literal description ("Mode: copy, move, ask").
- Status: new
- Old id: none (baseline=none)
- Main run: Two second looks saw this point: the one of reader g01 lowered it (a missing suggestion on TAB misleads nobody), the one of reader x1 reproduced it as major (the specification promises fixed values in the script). The lower rating stands; the operator may read the specification's sentence as a promise and raise it.
- Second look: lowered from major: the facts hold: all five are `String` (`CompletionCommand.java:39-40`, `CatalogueCommand.java:82-83`, `PlansCommand.java:91-93`, `DecomposeCommand.java:183-185`, `EpicCommand.java:866-868`), no `completionCandidates` is declared in `pm-operator`, and picocli derives candidates only from an enum type or that attribute (`CommandLine-4.7.7.java:8878`); the specification promises fixed values (`01-cli-and-installer.adoc:54`). The effect is a missing suggestion on TAB: the value can be typed, and nothing false is shown.
- Reader: g01-commands-a-11, x1-picocli-tree-5
- Cluster: C1

### CC-057 · minor · Checks written after parsing end in three different ways, none through `ParameterException`
- Area: 4 Conversion and validation / 5 Exit codes
- Where: `pm-operator completion fish`; `pm-operator catalogue <c> frobnicate`; `pm-operator catalogue <c> show extra`;   `pm-operator find`; `pm-operator epic cancel e --close-pr --keep-pr`; `pm-operator plan settings p --set landing`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/CompletionCommand.java:52-56`, `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java:113-114`, `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java:233-237`, `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:138-145`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:812-814`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:1054-1059`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:268-273`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1854-1861`
- What the code does: an unsupported shell, an unknown catalogue action and a wrong argument count throw
  `OperatorRefusedException` (exit `1`); an empty `find` text and two contradicting flags print to `err` themselves and
  `return 2` (the flags only after `gate().verify()`, so without a terminal the answer is exit `4`); `--changes` with
  `--tokens` and `--set` without `=` print themselves and return `1`, the latter after a read of the runtime. The one
  check that uses picocli's way is `PlanCommand.DepthConverter` (`PlanCommand.java:945-972`).
- Expected: one way for an input the parser accepted and the verb refuses, with one exit code.
- Why: `doc/design/terminal-client/01-commands.adoc:299` "`2` usage: an unknown verb, option, or option value";
  picocli 4.7.7 manual "10.2. Custom Validation" (`picocli-manual-4.7.7.txt:4489-4490`) "throw a ParameterException
  when validation fails: any ParameterExceptions will be caught and handled by picocli's built-in error handler".
  The design itself is not of one mind (see question 1 of reader g01-commands-a in `questions-all.md`).
- Reach: the calls above.
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-15-printed-output-and-refusals.md:81` deliverable 4 ("each local refusal has its own cause and exit code 2"), with CR2-303 (minor) at `:90`, located `.plan/orchestrator/ui-improvements-3/located/cli-1-choices-decisions-words.md:85`
- Second look: lowered from major: the three ways are there: `OperatorRefusedException(String)` with exit 1 (`CompletionCommand.java:52-56`, `CatalogueCommand.java:113-114`, `:233-237`; `OperatorRefusedException.java:504-506`), a printed line with `return 2` (`FindCommand.java:138-145`, `ActionSupport.contradicts` at `EpicCommand.java:812-814`, `:1054-1059`), and a printed line with `return 1` (`PlanCommand.java:268-273` through `refuse`, `:1854-1861`). Every one of them prints its cause; the difference is the exit code, and `01-commands.adoc` gives exit 1 to "a refusal the client makes itself", so the design allows part of it.
- Reader: g01-commands-a-12
- Cluster: none

### CC-058 · minor · `catalogue set` always sends `confirmed: true`, also where it could not know the member decides the host
- Area: 2 Options and parameters
- Where: `pm-operator catalogue <c> set <key> <member> <value>` for a member the preceding `show` does not list
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java:247-261`
- What the code does: the confirmation is asked only when `memberView != null && memberView.hostDeciding()`. A record
  or member absent from the read gives `memberView == null`, no question, and still `body.put(KEY_CONFIRMED, true)`.
- Expected: `confirmed` is true only after the operator confirmed or gave `--yes`.
- Why: `doc/design/terminal-client/01-commands.adoc:189` "`set <key> <member> <value>` shows a host-deciding member
  and its value and writes only after interactive confirmation (or `--yes`)". Minor because I could not establish
  that the read ever omits a host-deciding member.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g01-commands-a-13
- Cluster: C1

### CC-059 · minor · `@OperatorVerb` is read by no code and sits on reads and on the root
- Area: 8 Context and classification
- Where: every command class of the list
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/OperatorVerb.java:19-21`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:78`, `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:64`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:53`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectsCommand.java:49-50`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1174-1175`, `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java:42-43`, `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java:36`, `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java:144`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:52-53`, `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java:37-38`, `pm-operator/src/main/java/de/planmarshall/operator/DrainCommand.java:42-43`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorVerb.java`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorActs.java:68-88`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorVerb.java:18-27`, `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java:35`, `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:63`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1059`, `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java:37`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:555`
- What the code does: the Javadoc says the annotation marks a verb "subject to operator checks". `grep` finds no
  `OperatorVerb.class` in `src/main` or `src/test`. Whether a line is an act is decided by the name sets of
  `OperatorActs` and by `context.gate().verify()` in each `call()`. The annotation stands on `find`, `plans`,
  `projects`, `plan findings` and the root, all of which the specification lists as running without the checks, often
  beside `@ReadVerb`.
- Expected: one classification of a verb, read by the code that gates.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:61` lists `find`, `plans`, `projects`, `plan findings|watches` and the bare `pm-operator` among "the one
  list of the verbs that are no operator verbs". A new act that forgets `gate().verify()` and is missing from
  `OperatorActs` would carry the annotation and run unchecked.
- Same pattern, found by another reader (g03-commands-c, `@OperatorVerb` is read by nothing and sits on reads; act and read are classified in three places): `OperatorVerb` is documented as "Marks a command class or method as an operator verb subject to   operator checks", yet no code reads it (only `ReadVerb.class` is read, `ReportsCommand.java:555`). It sits on the   reads `needs`, `questions`, `lesson check` and the list form of `reports`, and not on `sweep`, which has an act form   (`--apply`). What is an act is decided three times: by each command's own `context.gate().verify()`, by the name   tables of `OperatorActs` (`case "sweep" -> isOn(verb, "--apply")`, `case "lesson" -> "release".equals(subcommand)`,   `case "reports", "project" -> true`), and by `@ReadVerb`.
- Same pattern, found by another reader (x1-picocli-tree, `@OperatorVerb` is read by nothing and sits on reads as well as on acts): The annotation's Javadoc says it "Marks a command class or method as an operator verb subject to operator checks". 94 of the 104 command classes carry it, among them the root (entered without the checks), `questions`, `find`, `needs`, `plans`, `projects`, `config show`, `config check`, `roles list|show`, `credentials status` and `lesson check`, all reads of the specification; `sweep`, an act with `--apply`, does not. No production code reads it (`isAnnotationPresent`/`getAnnotation` occur for `ReadVerb`, `Command` and `Option` only), and the test `pm-operator/src/test/java/de/planmarshall/operator/ReadVerbExitCodesTest.java:77-80` says so: "`@OperatorVerb` marks every verb alike and says nothing about whether it reads or acts".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g01-commands-a-16, g03-commands-c-16, x1-picocli-tree-9
- Cluster: C9

### CC-060 · minor · Prompt keys and words are decided in code by language, not taken from the catalogue
- Area: 6 Texts
- Where: the confirmations of `project release|unenrol`, `catalogue set`, the choice of `find`; printed views
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:914`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:941-943`, `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:438-440`, `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java:341`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1399-1401`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:888`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:360`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:1069`, `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java:393`
- What the code does: `yesKey` returns `j` "where the locale starts with `de`", `leaveKey` returns `v`; `"   n) "` is a
  literal; `catalogue set` accepts `y`, `yes`, `j` and `ja` in every language. The report head lower-cases a catalogue
  text unless the locale starts with `de`. The words `epic`, `job (`, `  after ` and the stored reason
  `Cancelled by operator` are English literals.
- Expected: keys and words come from the catalogue with their label.
- Why: `doc/design/terminal-client/01-commands.adoc:264` "The key of a prompt is a mnemonic of its label and therefore
  a text: it comes from the catalogue with the label and follows the language (`y) yes`, `j) ja`)"; `doc/specification/cli-and-security/01-cli-and-installer.adoc:188`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g01-commands-a-17
- Cluster: C2

### CC-061 · minor · A failed read is shown as an empty or a different result
- Area: 12 Java rules / 5 Refusals
- Where: `pm-operator client status` with an unreadable `install-records.json`; `pm-operator project release <unknown>`;   `pm-operator project release p --yes --reason x` on any `409`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java:76-86`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:711-719`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:653-660`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:615-620`
- What the code does: `catch (IOException _)` leaves the bundle list empty and the verb prints `No client bundles
  installed.` with exit `0`. `interactiveProject()` turns every answer but `200` and every `IOException` into `null`,
  so an unknown project is "summary unavailable" instead of the `404` text the same method prints further down
  (611-613). Every `409` of the release is printed as `operator.project.release.pending`, whatever code it carries.
- Expected: a file or an answer that cannot be read says so; a coded refusal prints its code's text.
- Why: java-core review rule "A `catch` block that is empty, or logs and continues with a `null` or default value, so
  the caller receives that value as if the operation had succeeded"; `03-dialogues.adoc:296`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g01-commands-a-18
- Cluster: C4

### CC-062 · minor · `client status` reports name, status and version, not the drift checks of the specification
- Area: design against the code
- Where: `pm-operator client status` (the specification's `harness status`)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java:130-141`
- What the code does: it prints one row per record with `name`, `status` (default `installed`) and `version`. It calls
  no drift check and names no scope, no modified or missing entry, no enforcer and no fix.
- Expected: per harness and scope the version, `bundle_outdated`, `bundle_modified` with entries, the enforcers.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:371-372` "Reports, per harness and scope, the installed `bundle_version`, the drift checks
  `bundle_outdated` and `bundle_modified` with the modified and missing entries …, and the harness-side enforcers".
  The work package that renames the verb (`doc/plans/harness-decision-log-hold-names.adoc:22`) promises no change of
  behaviour, so this is not covered by it.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g01-commands-a-19
- Cluster: C3

### CC-063 · minor · `plans --json --ended` opens a terminal although a machine-readable run opens none
- Area: 10 JLine / machine-readable output
- Where: `pm-operator plans --json --ended`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:108-112`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:122-133`
- What the code does: the comment at 109 says "A machine-readable run never opens a terminal", but only
  `json && !ended` takes that path. `--json --ended` goes into `runPrinted`, which calls `context.createTerminal()`,
  lends it to the context and closes it again before it delegates to `status`.
- Expected: no terminal is created for a run that prints one document.
- Why: the code's own stated rule (109) and `01-commands.adoc:255-256` (the stopped-runtime answers of
  `plans --json --ended` are documents, nothing else).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g01-commands-a-23
- Cluster: C1

### CC-064 · minor · Options and branches without effect or without a place in the design
- Area: 2 Options and parameters
- Where: `epic <id> --all`; `plan <id> --task`; `projects -f`; `project release --force`; `epic review --agree`;   `--project` on `epic decompose|review|instruct`; `plans --project .`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:96-97`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:787-791`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:561-566`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:161`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectsCommand.java:63`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:562-563`, `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java:62`, `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java:109`, `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java:113`, `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java:171`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:68-69`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:324`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:333`
- What the code does: `--all` of `epic` is parsed and unused. `--task`, `-f`, `--force`, `--agree` and the three
  `--project` are accepted and appear in no listing of the design. `ALL_PROJECTS = "."` reads `--project .` as "every
  project", but `ProjectSelector.rewrite` replaces the dot with the working directory's project before the parse
  (`ProjectSelector.java:152-158`), so the branch is not reached from the shell, and it contradicts
  `02-levels.adoc:74`.
- Expected: the design lists what the verbs take; nothing is parsed that does nothing.
- Why: `doc/design/terminal-client/01-commands.adoc:41`, `:48`, `:79-83`, `:142-148`; `19-actions.adoc:37-47`;
  `17-projects.adoc:30`, `:40`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g01-commands-a-24
- Cluster: C1

### CC-065 · minor · One level of three is checked by hand in three commands and refused with exit 1, beside a literal exit 2 for the sibling case
- Area: 3 ArgGroup / 5 Exit codes
- Where: `config show|set|unset --machine --project <p>`, `config harnesses --project <p>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1089`
- What the code does: `--machine`, `--project`, `--plan` are declared three times (:1070-1079, :1252-1261, :1309-1318) and compared in `oneLevel` (:777); two levels end in `refuse(…ONE_LEVEL…)` = exit 1 (:1090, :1283, :1340; `refuseTwoLevels` :793-809). The aspect verbs check "`--plan` beside another option" by hand as well (:1526, :1611, :1671). An aspect that has no project level returns a literal `2` after printing (`noProjectLevel`, :1695-1699). The same kind of mistake (an option combination the verb does not take) so ends with 1 in one place and 2 in the other.
- Expected: one declaration of the level options and one exit code for a combination the grammar does not allow.
- Why: `doc/design/terminal-client/01-commands.adoc:132` (`<level>:   --machine (the default) | --project <project_id>|.|? | --plan <plan_id>|?`), `:292-297` (1 refused, 2 usage). picocli 4.7.7 manual "8.1. Mutually Exclusive Options" (`picocli-manual-4.7.7.txt:2904`) and "10.2. Custom Validation" (`:4485-4492`: "throw a ParameterException when validation fails … This can be obtained from the CommandSpec, which in turn can be obtained from a @Spec-annotated field").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g02-commands-b-10
- Cluster: C1

### CC-066 · minor · The timing options of `runtime stop|restart|upgrade` are declared three times; contradicting forms are dropped silently
- Area: 3 Mixin / 4 Validation
- Where: `runtime stop --withdraw --now`, `runtime upgrade --check --notes --withdraw 1.2.3`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java:168`
- What the code does: `--drain`, `--when-done`, `--now` are repeated in `StopCommand` (:168-175), `RestartCommand` (:299-306) and `UpgradeCommand` (:374-381), each with its own description text; the one conflict that is checked is printed by `rejectContradiction` (:107-118) with a literal exit 2. `stop --withdraw` returns before the timing is looked at (:192-194), so `--now` beside it is ignored; `upgrade` takes the first of `--notes`, `--check`, `--withdraw` in an if-chain (:397-407) and ignores the others and a `<version>`.
- Expected: one declaration of the timing, and forms the design writes as separate lines are not combinable.
- Why: `doc/design/terminal-client/25-system.adoc:26-33` (separate forms `runtime stop --withdraw`, `runtime upgrade --check`, `runtime upgrade [<version>] [--when-done|--now]`, `runtime upgrade --withdraw`, `runtime upgrade --notes`); the text of the timing conflict itself is by design (`:409-411`). picocli manual "18.2. Mixins" (`picocli-manual-4.7.7.txt:9039`), "8.1. Mutually Exclusive Options" (`:2904`).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g02-commands-b-11
- Cluster: C1

### CC-067 · minor · `runtime upgrade --notes` and `--withdraw` fail with a generic error when no runtime runs
- Area: 5 Exit codes
- Where: `pm-operator runtime upgrade --notes`, `runtime upgrade --withdraw` without a runtime
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java:413`
- What the code does: both paths call `context.runtime(false)` (:413, :544), which does not start the runtime; the `RuntimeUnavailableException` (an `IOException`) is not caught in the verb and reaches the root's handler, which prints `upgrade: <message>` and exits 1.
- Expected: the verb starts the runtime like every verb outside the closed list, or answers its own "not running" line.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:172` ("the normative, closed list of the commands that work without a running runtime; exactly these seven") and `:239` ("every other command starts the runtime on demand").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g02-commands-b-12
- Cluster: C4

### CC-068 · minor · A refused change of `config consents` exits 0, and an unknown `--withdraw` kind answers "No consent is remembered."
- Area: 5 Exit codes
- Where: `pm-operator config consents --withdraw <kind>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1798`
- What the code does: on 409 the verb prints the current value and `return 0` (:1798-1812) without the "Apply yours again?" question. `withdrawByKind` refuses a kind that is not in the list with `CONSENTS_NONE` (:1774-1775; `operator.consents.none=No consent is remembered.`, `operator.en.properties:265`), also when other consents are remembered or the word is no kind at all.
- Expected: a change that was not applied is not reported as done, and the refusal names the kind that was not found.
- Why: `doc/design/terminal-client/08-transcripts-later.adoc:244` ("asks `Apply yours again? [Enter]   k) keep the current value`. Every setting of `config` does the same"); `doc/design/terminal-client/01-commands.adoc:292-294` (exit 1 refused).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g02-commands-b-14
- Cluster: C4

### CC-069 · minor · The conflict path of `config documents` prints an unsanitized value under a key of the web client and does not read a broken body
- Area: 4 Validation / 12 Java rules
- Where: `pm-operator config documents --mode move` while another client changes the mode
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:2152`
- What the code does: `MachineSettingsUpdateResult.fromJson(response.bodyText())` (:2152) is not guarded, the text is `web.settings.conflict.refused` (:2153) and its value is `Objects.toString(conflict.currentValue(), "")` (:2154) without `TerminalSanitizer`, where the same case in `config consents` sanitizes (:1810). `-y, --yes` is described as "Apply again on a conflict with the current value" (:1959) and also skips the confirmation (:1992). The done line prints the wire value (`Map.of("mode", value)`, :2166).
- Expected: the terminal's own conflict text with a sanitized, translated value, and a `--yes` text that says what it answers.
- Why: `doc/design/terminal-client/08-transcripts-later.adoc:244` (the line `Changed meanwhile: it is now Ask each time. Yours was not applied.`).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g02-commands-b-15
- Cluster: C4

### CC-070 · minor · `config cleanup` parses its durations by hand and ends three kinds of wrong input with three exit codes
- Area: 4 Validation / 5 Exit codes
- Where: `pm-operator config cleanup --plans abc`, `config cleanup --project . --reports 30`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCleanupCommand.java:610`
- What the code does: the duration options are strings parsed in `parseDays` (:610-620); a value that is no number ends as exit 1 (:133), `--project` beside a machine-only option as a literal `return 2` (:120-124), a missing choice as a literal `return 3` (:387). The answer typed at the prompt is printed back unsanitized (`Map.of("input", answer, …)`, :351). `MachineSettingsUpdateResult.fromJson` at :425 is unguarded.
- Expected: a value that is no duration is a usage error of the option, named with the option.
- Why: `doc/design/terminal-client/01-commands.adoc:296-297` (exit 2: unknown option value); `doc/design/terminal-client/26-cleanup.adoc:204` (the machine-only refusal `operator.cleanup.machine_only` itself is by design).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g02-commands-b-16
- Cluster: C1

### CC-071 · minor · The store confirmation of `credentials` offers `?` and takes it as "back"
- Area: 4 Validation
- Where: `pm-operator credentials set <provider>` / `rotate`, answer `?`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/CredentialsCommand.java:539`
- What the code does: `confirm` (:539-555) returns YES for `operator.key.yes` and BACK for every other answer; the question text is `Store the new token? y) store   b) back   ?   ›` (`operator.en.properties:289`), so `?` — and a mistyped key — ends as "not stored" with exit 0 (:330-334).
- Expected: `?` explains, an unknown key asks again.
- Why: `doc/design/terminal-client/08-transcripts-later.adoc:262` shows `Store the new token? [Enter]   b) back   ?   ›` (also: the design stores on `Enter`, the catalogue and code on `y`).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g02-commands-b-17
- Cluster: C2

### CC-072 · minor · Commands are built by hand as helpers of other commands and carry mutable state set from outside
- Area: 8 Structure / 12 Java rules
- Where: `config consents`, `config documents`, `config cleanup`, `credentials *`, `runtime upgrade`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/CredentialsCommand.java:585`
- What the code does: `new ConfigCommand(context).readSettings()` / `readSettingsQuiet()` is called from `ConfigCommand.java:1725`, `:1926`, `:1973`, `ConfigCleanupCommand.java:128`, `:589`, `CredentialsCommand.java:475`, `RuntimeCommand.java:508`; the sub-commands of `credentials` create `new CredentialsCommand(context)` (:585) and then set its non-final fields (:96-107) before they call it. The instances have no `spec` of the parsed command line; they work because the helpers do not touch it.
- Expected: reading the settings and storing a credential are plain collaborators, not picocli command objects built past the factory.
- Why: `CLAUDE.md` Code Standards: "final fields"; picocli 4.7.7 manual "17.7. @ParentCommand Annotation" (`picocli-manual-4.7.7.txt:8120-8126`: "subcommand fields annotated with @ParentCommand are initialized with a reference to the parent command").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g02-commands-b-18
- Cluster: C9

### CC-073 · minor · `system --watch` ends silently with exit 0 when the stream cannot be opened, and a local refusal of `web pair` is thrown as `IOException`
- Area: 5 Exit codes / 12 Java rules
- Where: `pm-operator system --watch`, `pm-operator web pair`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java:126`
- What the code does: `followSystem` returns 0 when the events answer is not 200 or no event stream (:126-128) and swallows every `IOException` of the stream (:136-138), so a watch that never started looks like a finished one. `PairCommand` reports a missing code by `throw new IOException(MessageCatalogue.format(…, "operator.entry.no_code", …))` (`WebCommand.java:201-202`), which the root handler prints as `pair: <text>`, exit 1, where the module has `OperatorRefusedException` for a refusal.
- Expected: a watch that cannot follow says so; a refusal is a refusal type.
- Why: `doc/design/terminal-client/25-system.adoc:36` ("`--watch` prints it again as figures change"); `doc/design/terminal-client/01-commands.adoc:292-294`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g02-commands-b-19
- Cluster: C4

### CC-074 · minor · The answer type of a part is never read: several options and a value are asked as one choice
- Area: design against the code (decisions)
- Where: `answer <id>`, the dialogue and the direct form, on a decision whose part has `answer_type` `several_options` or `value`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:2320-2336`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:2452-2456`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:2893-2897`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:2431`
- What the code does: no line of the class calls `part.answerType()`; the only use of `AnswerType` is the synthetic part
  at 2431. `partOffers` builds `Choose: <range>` for every part, `pickOption` matches exactly one key, and `submitChoice`
  sends one `option`. A part that takes several options can be answered with one only; a part that takes a value shows
  an empty range and nothing but own words.
- Expected: a part is asked in the form its answer type names, or the dialogue says that this client cannot answer it and sends nothing.
- Why: `doc/design/shared/decisions.adoc:35`: a part carries "question, answer type (one option, several options, a
  value), options or the value's bounds", and line 42: a client "never fills a gap with a guess". `pm-api` carries the
  three types (`pm-api/src/main/java/de/planmarshall/api/decision/AnswerType.java:18-20`).
  `doc/design/terminal-client/14-transcripts-decisions.adoc` has a transcript for one option only (see question 2 of reader g03-commands-c in `questions-all.md`).
- Reach: `answer <id>` on such a decision. Whether a shipped workflow raises one today was not checked; the contract allows it.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced; main run set minor from major: the review before filing: the reader did not show that a runtime or the mock serves a part of the type several options or value today, so the state is not shown to be reached; a branch no call is shown to reach is minor
- Reader: g03-commands-c-5
- Cluster: C6

### CC-075 · minor · `--action` of `answer` is a free string checked after the decision is read; an unknown value exits 3 on stdout
- Area: 4 Conversion and validation
- Where: `pm-operator answer <id> --action <anything>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:191-193`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:587-591`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:650-653`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:673-682`
- What the code does: `@Option(names = "--action", description = "Action (answer, waive, decline, withdraw)") @Nullable String action;`
  has no converter and no candidates. `namedAction` lower-cases it, `submitAnswer` compares it with a list
  (`WAIVER_ACTIONS` / `DECISION_ACTIONS`) after two requests to the runtime, and `notOffered` prints
  `operator.decision.invalid_choice` on stdout and returns `3`. The value `later` is accepted and missing from the help
  text; the generated completion has no values to offer.
- Expected: an unknown value of `--action` is a usage error (exit `2`) before any request, and the completion offers the values.
- Why: `doc/design/terminal-client/01-commands.adoc:298-299`: "`2` usage: an unknown verb, option, or option value
  (picocli)", and `:301-302`: `3` is a run that "stopped at a choice it was not given".
  `doc/specification/cli-and-security/01-cli-and-installer.adoc:54`: the completion "completes verbs, options and fixed
  values". picocli 4.7.7 manual "10.2. Custom Validation" (`picocli-manual-4.7.7.txt:4485-4493`).
- Reach: `pm-operator answer Q-007 --action wave`.
- Status: new
- Old id: none (baseline=none)
- Second look: lowered from major: the facts hold: `--action` is a `String` without candidates (`AnswerCommand.java:191-193`), `submitAnswer` reads the decision first (`:587-591`) and an unknown value ends in `notOffered`, exit 3 on stdout (`:673-682`). The person is told "Please choose a valid option or action." and nothing is sent, so nobody is misled and no task needs a detour; what deviates is the exit code (3 instead of the 2 of `01-commands.adoc:298-299`), the stream and the missing completion values.
- Reader: g03-commands-c-8
- Cluster: C1

### CC-076 · minor · A missing sub-verb or required argument ends five different ways, none through a `ParameterException`
- Area: 4 Validation / 5 Exit codes
- Where: `pm-operator accept-edit`, `lesson`, `recipe`, `lesson check`, `reports read`, `enrol-harness` without their argument
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:104-108`, `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java:66-69`, `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java:150-152`, `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java:168-171`, `pm-operator/src/main/java/de/planmarshall/operator/RecipeCommand.java:47-50`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:268-269`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:285-289`, `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java:66-68`, `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java:89-94`
- What the code does: `accept-edit` alone prints the usage on stderr and returns `2`; `lesson` and `recipe` alone
  print the usage on stdout and return `0`; `lesson check` without an id (`arity = "0..1"`) prints a catalogue line and
  returns `1`; `reports read` without ids (`arity = "0..*"`) throws `OperatorRefusedException` (exit `1`);
  `enrol-harness` without an id (`arity = "0..1"`, default `""`) prints `enrolment.harness.unsupported_client` with an
  empty name and returns a literal `2`.
- Expected: one way for a missing sub-verb and one for a missing required argument, with the exit code of the table.
- Why: `doc/design/terminal-client/01-commands.adoc:298-299` (usage is `2`); picocli 4.7.7 manual "17.17. Required
  Subcommands" (`picocli-manual-4.7.7.txt:8893-8899`) and "10.2. Custom Validation" (`:4485-4493`): a failed check is a
  `ParameterException` built from the `@Spec` command line, which the one handler renders. The design's only stated
  exception is `find` (`01-commands.adoc:197`, an empty text is a catalogue refusal).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g03-commands-c-9
- Cluster: C1

### CC-077 · minor · The keys of the decision dialogue are hard-coded per language in the class; their labels come from the catalogue
- Area: 6 Help and usage texts / 11 keys in one place
- Where: `answer <id>`, every prompt of the dialogue
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:79`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:110-112`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:1106-1115`
- What the code does: `Keys.ENGLISH = new Keys("q", "b", "m", "l", "y", "d", "e")` and
  `Keys.GERMAN = new Keys("v", "z", "n", "s", "w", "a", "b")`, chosen by `LOCALE_DE.equals(locale)`; own words, none
  fits and choose-an-option are the constants `w`, `x`, `o`. The prompt texts that show these letters are catalogue
  texts (`operator.decision.prompt.back` = `b) back` / `z) zurück`, `14-transcripts-decisions.adoc:491-493`). Only the
  chat key is read from the catalogue (`operator.actions.key.chat`, line 1871). A changed catalogue label, or a third
  language pack, shows one letter and accepts another.
- Expected: the letter a prompt accepts is read from the same catalogue entry that shows it.
- Why: `doc/design/terminal-client/01-commands.adoc:264`: "The key of a prompt is a mnemonic of its label and therefore
  a text: it comes from the catalogue with the label and follows the language".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g03-commands-c-13
- Cluster: C2

### CC-078 · minor · A dialogue key wins over an option that has the same key; the direct form decides the other way
- Area: design against the code (decisions)
- Where: `answer <id>` in the dialogue, on a decision with an option keyed like a dialogue key (`l`, `q`, `w`, `x`, `m`, `b`, `h`; German `s`, `v`, `n`, `z`, `t`)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:1694`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:1947-1963`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:641-663`
- What the code does: `askPartOnce` tests the chat key, `answerOrLeave` then back, note, own words, none fits, leave and
  later, and only afterwards `pickOutcome` looks the input up among the options. An option keyed `l` cannot be chosen:
  `l` leaves the decision for later. The direct form states the opposite rule in its Javadoc: "an option keyed `l`,
  `x`, `y` or `d` is answered as that option" (`isOptionKey` first, 654).
- Expected: one rule for both forms, stated in the design.
- Why: an option's key is a free string in the contract (`pm-api/src/main/java/de/planmarshall/api/decision/DecisionOption.java:22`:
  "`"1"`, `"rebase"`, `"yes"`"); `doc/design/shared/decisions.adoc:39` names "key, label" without a grammar
  (question 2 of reader g03-commands-c in `questions-all.md`).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g03-commands-c-14
- Cluster: C6

### CC-079 · minor · Branches behind the operator gate that no call reaches, one with an English literal and one option without effect
- Area: 2 Options / 12 Java rules
- Where: no call: `answer <id> -i`; `plan cancel <id>` without a terminal
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:199-200`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:382-387`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:295-298`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorGate.java:93-98`
- What the code does: both verbs call `context.gate().verify()` first, which throws when
  `!context.isInteractiveTerminal()`. After it, `if (interactive || context.isInteractiveTerminal())` is always true, so
  `-i`/`--interactive` changes nothing and the printing branch below it (385-387) never runs. In `askForReason`,
  `if (!context.isInteractiveTerminal())` never holds; it would send the literal reason
  `"Cancelled by operator"` / `"Abandoned by operator"`, which is no catalogue text.
- Expected: no option without effect and no branch the gate excludes.
- Why: brief, "a branch no call reaches is a minor finding of its own"; `-i` is in no listing of
  `doc/design/terminal-client/01-commands.adoc:150-152`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g03-commands-c-15
- Cluster: C9

### CC-080 · minor · The confirmations of `accept-edit` and `enrol-harness` take any word that starts with `y` or `j`, beside `Answers.isYes`
- Area: 4 Validation / 10 JLine
- Where: `pm-operator accept-edit <form> …`, `pm-operator enrol-harness <harness_id>`, the confirmation
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:398-407`, `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java:252-262`, `pm-operator/src/main/java/de/planmarshall/operator/Answers.java:31-33`
- What the code does: both end with `return answer.startsWith("y") || answer.startsWith("j");`, so `jein`, `yikes` or
  a pasted path starting with `j` re-baselines a digest. `Answers.isYes` (same package) accepts exactly `y`, `j`,
  `yes`, `ja`. The two copies also differ in what they catch: `AcceptEditCommand` catches
  `EndOfFileException | IOError` (400), `EnrolHarnessCommand` only `EndOfFileException` (255), so a failed read ends
  one as "declined" and the other as an uncaught `java.io.IOError`.
- Expected: one yes, and one handling of a failed read, for both confirmations.
- Why: `Answers.java:16-21` is the module's stated rule for the yes/no questions of the catalogue. JLine 4.7.1
  `src/LineReader.java:631` documents `readLine(String)` as "@throws java.io.IOError in case of other i/o errors".
  Catching an `Error` is against `java-core` (`standards/java-core-patterns.md:39`, "Never catch `Throwable` or
  `Error`"), which JLine's contract contradicts here: at most a question (question 4 of reader g03-commands-c in `questions-all.md`).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g03-commands-c-17
- Cluster: C2

### CC-081 · minor · `reports open` prints a refused detail without stripping control sequences, and a malformed escape in a detail ends as a JDK message
- Area: 5 Refusals (own error printing)
- Where: `pm-operator reports open <report_id>` on a report whose detail is a local-API path that is no view
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:449-454`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:475`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:484-491`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:552`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:559-561`
- What the code does: a detail that is no path is stripped (`ConsoleNotice.stripControlSequences(detail.trim())`), but
  a path that maps to no verb goes through `List.of(path)` and comes back from `forbiddenAct` as `args.getFirst()`
  (552, 560), the raw detail, which line 451-453 prints into `operator.reports.open_refused`.
  `URLDecoder.decode(part, UTF_8)` (475) throws `IllegalArgumentException` for a malformed `%` escape; nothing catches
  it, and the one handler prints `open: <JDK message>` with exit `1`.
- Expected: every text of a report that reaches the terminal is stripped, and an unreadable detail is the refusal `operator.reports.open_refused`.
- Why: the file strips every other field of a report (`ReportsCommand.java:153`, `:171`, `:192`, `:197-201`, `:230`);
  `doc/design/terminal-client/24-reports.adoc:29`: every other detail is refused "as `operator.reports.open_refused`".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g03-commands-c-18
- Cluster: C4

### CC-082 · minor · `reports read --all` accepts a `204` and then parses its empty body
- Area: 5 Refusals
- Where: `pm-operator reports read --all` against a runtime that answers the mark request with `204`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:314-315`, `pm-api/src/main/java/de/planmarshall/api/report/ReadReportsResponse.java:92-97`
- What the code does: `if (response.status() == 200 || response.status() == 204) { var parsed = ReadReportsResponse.fromJson(response.bodyText());`.
  `fromJson` throws `JsonFormatException` when the text is no JSON object, so the accepted `204` ends as an error after
  the reports were marked. `readByIds` (342-350) handles the same `204` without parsing.
- Expected: a `204` prints the count of the ids that were sent, or is not accepted.
- Why: a branch the code names and cannot pass. Whether the runtime answers `204` here was not checked.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g03-commands-c-19
- Cluster: C4

### CC-083 · minor · `LoadRefusal` formats the fix line without the arguments its text names
- Area: 5 Refusals and exit codes
- Where: `pm-operator plans`, a level whose read is refused with a code whose fix has a placeholder   (`enrolment_tampered`)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/LoadRefusal.java:44-51`, `pm-operator/src/main/java/de/planmarshall/operator/LoadRefusal.java:128-130`
- What the code does: `fixOf` calls `ErrorTexts.fix(locale, ApiErrorCode.fromWireOrNull(code))`, the overload
  without arguments, and `of(locale, response, level)` never reads the body's scalar members. The printed path
  collects them (`OperatorRefusedException.argumentsOf`, `OperatorRefusedException.java:443-457`) because
  `error.enrolment_tampered.fix=… pm-operator accept-edit enrolment {project_id}.` needs one
  (`pm-api/src/main/resources/messages/error.en.properties:127`).
- Expected: the full-screen level shows the same fix line as the printed refusal, with the project id.
- Why: `OperatorRefusedException.java:437-438`: "the fix line of `enrolment_tampered` names the project id the body
  carries, so the renderer needs it"; `doc/design/terminal-client/03-dialogues.adoc:296` (text of the code and the
  fix).
- Note: whether a read route of the overview answers `enrolment_tampered` was not confirmed, hence minor.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-3
- Cluster: C4

### CC-084 · minor · Three parsers read the refusal body and accept different shapes
- Area: 5 Refusals and exit codes
- Where: `pm-operator plans` (level refusals), `plan add` / `epic add` (start acts), every printed refusal
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/OperatorRefusedException.java:409-419`, `pm-operator/src/main/java/de/planmarshall/operator/LoadRefusal.java:136-143`, `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java:293-298`, `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java:353-366`
- What the code does: `OperatorRefusedException.extractFromMap` takes the code from `error.code`, a string `error`,
  or a flat `code`. `LoadRefusal.codeOf` and `StartActException.codeOf` read only a string `error`
  (`JsonTree.string(body, "error")`). `StartActException` parses the same body three times (the refusal, `message`,
  `error`) and keeps a `code` beside `refusal.code()` that can differ from it.
- Expected: one reading of a refusal body, so a body the printed path names by its code is not the unknown refusal
  in a level or in `StartActException.code()`.
- Why: `OperatorRefusedException.java:33-37` states the four kinds as the one model of a refusal; the pattern
  produces a level that shows `error.unknown.*` for a refusal the printed verb names.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-4
- Cluster: C4

### CC-085 · minor · `verifyAct` turns the gate's refusal into a local refusal: exit code 1, wrong cause and fix, JSON code `refused`
- Area: 5 Refusals and exit codes
- Where: an act out of a full-screen view or a dialogue source in a refused environment   (`WorkActionsClient`, `OnboardingSource`, `AspectRunSource`, `OverviewFullScreenApp`)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/OperatorGate.java:124-130`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorRefusedException.java:147-156`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorRefusedException.java:504-506`, `pm-operator/src/main/java/de/planmarshall/operator/RefusalRenderer.java:120-125`
- What the code does: `verifyAct` throws `new OperatorRefusedException(e.getMessage())`, which drops
  `exitCode` (4), `refusalKey` and `refusalParams`. The exception is `Kind.LOCAL`, `exitCode()` is always
  `PmOperator.EXIT_FAILURE`, `RefusalRenderer.errorCode` answers `refused`, and `linesOf` prints the gate's sentence
  followed by `operator.refusal.local.cause` and `.fix` ("Remove the condition the line above names, then run the
  command again.") in place of `operator.gate.*.cause` and `.fix`.
- Expected: a refusal of the operator checks keeps code 4, the gate's three texts and `operator_checks` on every
  way it leaves.
- Why: `doc/design/terminal-client/04-console.adoc:312`: "an act is refused with exit code `4` and the catalogue
  text whether it was typed in the console or run as one shell command";
  `doc/design/terminal-client/01-commands.adoc:258`: "`operator_checks` for an operator act the gate refused".
- Note: no shell verb was found that reaches `verifyAct` without its own `gate().verify()` first (65 call sites),
  so today the effect is the text in a view's status row; a verb that relies on the seam alone would exit 1.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-5
- Cluster: C4

### CC-086 · minor · The closed list of direct file reads is incomplete and guards only its own constants
- Area: design against the code (Runtime Access, direct file reads)
- Where: `status`, `system`, `plans`, the entry, every operator check
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/DirectFileAccess.java:62-68`, `pm-operator/src/main/java/de/planmarshall/operator/DirectFileAccess.java:88-94`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:177`, `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java:137`, `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java:94`, `pm-operator/src/main/java/de/planmarshall/operator/RuntimeActDialogue.java:253`, `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java:225`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorGate.java:175-177`
- What the code does: `allowedPaths()` lists four files; the specification's list also has
  `profiles/<harness_id>.json` with `profiles/verification/<harness_id>.json`, which `OperatorGate.harnessesFor`
  reads through `ProfileDocumentReader` without this class. `checkAllowed` is called only with the class's own three
  constants, so it cannot refuse; five reads of `state/runtime.json` go past `directFiles()` straight to
  `RuntimeRecord.read(context.paths().runtimeRecord())`. `checkAllowed` compares the normalised target with
  `paths.base()` as it stands and throws `java.lang.SecurityException`.
- Expected: one statement of the closed list that matches the specification and that every direct read passes, or
  no class that says it enforces one.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:173` ("This is the normative, closed list …");
  the class Javadoc `DirectFileAccess.java:23-33` claims "Enforces the closed list".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-6
- Cluster: C9

### CC-087 · minor · `enrol-harness` runs the version probe in the client process and resolves the executable from the probe's first word or the client id
- Area: design against the code (operator channel, harness enrolment)
- Where: `pm-operator enrol-harness <harness_id>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/HarnessDiscovery.java:138-147`, `pm-operator/src/main/java/de/planmarshall/operator/HarnessDiscovery.java:210-224`
- What the code does: `probeVersion` starts the executable with `new ProcessBuilder(command)` inside `pm-operator`,
  with an allow-listed environment and a 10 s bound. The executable is `resolveExecutable(probe.getFirst(), …)`, or
  `resolveExecutable(client, …)` where the profile declares no probe; `headless.executable` is never read (the shipped
  `antigravity` profile names `agy`, `pm-api/src/main/resources/profiles/antigravity.json:24`, so the no-probe branch
  would look for a file called `antigravity`).
- Expected: the probe runs as the specification says, and the path recorded is that of `headless.executable`.
- Why: `doc/specification/cli-and-security/02-operator-channel.adoc:164`: "they resolve the absolute path of the
  profile's `headless.executable`, run the profile's version probe as a probe job (… Job Runtime Specification, Probe
  Jobs), and record the path, version, and digest".
- Note: the Probe Jobs page lives in `pm-mcp-core` and was not read; the no-probe branch is reached only by a
  machine profile without `version_probe` (all four shipped profiles have one). See question 2 of reader g04-context-refusals in `questions-all.md`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-7
- Cluster: C3

### CC-088 · minor · English sentences of exceptions reach the operator beside the catalogue
- Area: 6 Help and usage texts / 5 Refusals
- Where: `pm-operator enrol-harness <harness_id>` with a failing probe; any verb whose exception is none of the   three the handler knows
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/HarnessDiscovery.java:150-151`, `pm-operator/src/main/java/de/planmarshall/operator/HarnessDiscovery.java:248-257`, `pm-operator/src/main/java/de/planmarshall/operator/HarnessDiscovery.java:268`, `pm-operator/src/main/java/de/planmarshall/operator/HarnessDiscovery.java:286-291`, `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java:104-107`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorStateDirectory.java:129-139`, `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java:93`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:551-558`
- What the code does: `HarnessProbeException` carries literals such as `"version probe of " + executable + " timed
  out"`, which `EnrolHarnessCommand` puts into the catalogue text as `{reason}`. `InsecureOperatorFileException`
  (`"has mode 0755, expected 0700"`), `IllegalArgumentException("The link id names no operator act: …")`,
  `IllegalStateException` and `SecurityException` end in the handler's last branch, which prints
  `command.getCommandName() + ": " + message` as it stands.
- Expected: every sentence the operator reads comes from the catalogue in the interface language.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:222` ("Texts: `pm-operator` only: the message
  catalogue of `pm-api`"); `doc/design/terminal-client/03-dialogues.adoc:296` ("A local condition … prints its own
  text").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-8
- Cluster: C4

### CC-089 · minor · `StartActException` is an unchecked exception for a refusal the dialogue is meant to recover from
- Area: 12 Java rules
- Where: `pm-operator plan add …`, `epic add …`, `recipe run …`, an act the runtime refuses
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java:90-102`, `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java:274-278`, `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:174-178`
- What the code does: `static final class StartActException extends RuntimeException`, thrown by `act` for every
  status but 200 and named only in a Javadoc `@throws`. The compiler holds no caller to it; the one general catch,
  `StartDialogue.java:174`, prints the text and returns `EXIT_FAILURE`, although the class comment says "the dialogue
  prints `message(String)` … and asks again".
- Expected: a runtime refusal is a checked failure like `OperatorRefusedException`, which the same class throws two
  methods further down for the same condition.
- Why: `pm-dev-java:java-core`, `standards/java-core-patterns.md` "Java Exception Handling": "Use checked exceptions
  for recoverable conditions. Use unchecked exceptions for programming errors".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-9
- Cluster: C9

### CC-090 · minor · A test switch read from the process sits in the production browser opener, beside the injected seam
- Area: 8 Scoped values and the factory (test seams)
- Where: `pm-operator web open`, the entry on the desktop
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java:476-481`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java:162-169`
- What the code does: `defaultBrowserOpen` throws when `Boolean.getBoolean("pm.test.no.browser")` or
  `System.getenv("PM_TEST_NO_BROWSER") != null`. It reads the real process, not `context.environment()`, and it is a
  second way to switch the browser off beside `Seams.browserOpener`. A variable of that name in the operator's
  shell stops `web open` with "Headless or non-desktop environment: browser not supported".
- Expected: the context's `BrowserOpener` seam is the one way a test replaces the browser.
- Why: the audit's rule for area 8, "one way, bound once at the root, never a static field set on the side"; the
  class comment `OperatorContext.java:42-44` ("Tests pass their own").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-10
- Cluster: C9

### CC-091 · minor · Two `TerminalTitle.set` overloads read `System.getenv()` and assume a terminal; no production code calls them
- Area: 8 Scoped values and the factory / 10 JLine
- Where: no call reaches them (only `TerminalTitleTest`); the console uses the four-argument form
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/TerminalTitle.java:41-43`, `pm-operator/src/main/java/de/planmarshall/operator/TerminalTitle.java:53-55`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:2093`
- What the code does: `set(terminal, title)` passes `System.getenv()`, and `set(terminal, environment, title)`
  passes `tty = true`, so the pipe rule of the capability decision cannot apply through either. Both are public.
- Expected: one entry that takes the environment and the terminal flag from the context.
- Why: `doc/design/terminal-client/04-console.adoc:322` ("no SGR, no OSC title or notification … (the dumb rule)")
  and the class comment `TerminalTitle.java:23-24` ("A terminal under the dumb or pipe rule receives no OSC title at
  all"). A branch no call reaches, hence minor.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-11
- Cluster: C9

### CC-092 · minor · A refused read of the listener's state is reported as "the runtime reports no address"
- Area: 5 Refusals and exit codes
- Where: `pm-operator web enable --lan`, after the yes, when `GET /api/v1/status/connection` answers another status   than 200
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/LanListenerOpening.java:240-244`, `pm-operator/src/main/java/de/planmarshall/operator/LanListenerOpening.java:204-207`
- What the code does: `listener()` returns `null` for `response.status() != 200`, and `showWayIn` then prints the
  refusal `not_reported` with the cause `no_address`. The refusal the runtime sent (its code and message) is dropped,
  while a transport failure two lines above is shown with its own text (`NO_CODE`,
  `OperatorRefusedException.screenText`).
- Expected: a refused read is shown as that refusal, as the pairing request's refusal is at `:229-232`.
- Why: the class comment `LanListenerOpening.java:42-44`: "a code the runtime did not issue is reported with the
  runtime's reason"; `doc/design/terminal-client/05-transcripts-entry.adoc:145` ("says so and why").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-13
- Cluster: C4

### CC-093 · minor · A level's read failure is given the raw message as its cause
- Area: 5 Refusals / output safety
- Where: `pm-operator plans`, a read that fails before the runtime answers
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/LoadRefusal.java:61-68`, `pm-operator/src/main/java/de/planmarshall/operator/LoadRefusal.java:70-81`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:675`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1016`
- What the code does: `of(locale, reason, level)` puts any non-blank `reason` on the cause line (sanitised, not
  localised). `unreachable` exists so that this does not happen ("never the message of the failure, which is raw,
  unlocalised and may name what the operator cannot act on"), yet the overview's callers pass
  `failure.getMessage()` to the first form.
- Expected: one way to build the refusal of a failed read, the catalogue's cause.
- Why: the Javadoc quoted, `LoadRefusal.java:71-73`; `doc/design/terminal-client/03-dialogues.adoc:296`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-14
- Cluster: C4

### CC-094 · minor · The history search ends at ESC and leaves the rest of a key's sequence in the input (staged: CR2-320)
- Area: 10 JLine
- Where: console prompt, Ctrl+R, then an arrow key, Home, End or Delete
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:525-527`
- What the code does: the widget reads single characters (`terminal.reader().read()`) and treats `c == 27` as "done". A key that sends `ESC [ C` or `ESC O C` ends the search at its first byte; the bytes behind it are read by the line editor as text. The match found so far is also not taken (`replaceBuffer` only on Enter).
- Expected: a key sequence is read as one key.
- Why: `doc/design/terminal-client/04-console.adoc:265-268` (`↑`, `↓`, `Ctrl+R`: the history of typed commands); JLine reads keys through `BindingReader` (`library/jline-4.7.1/src/BindingReader.java`), which this widget bypasses.
- Status: new
- Old id: none (baseline=none); ledger, by the reader's statement and not checked by a second look: CR2-320
- Second look: not needed (never a blocker or major)
- Reader: g05-7
- Cluster: C5

### CC-095 · minor · `--by` and `--project` values are a list of the completer, not of the option (staged: CR2-318)
- Area: 7 completion
- Where: console prompt, `system --by ` Tab; shell completion of `--by`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:228-240`, `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java:75`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:91`, `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java:112`, `pm-operator/src/main/java/de/planmarshall/operator/CompletionCommand.java:58`
- What the code does: for any option named `--by` the completer offers the literals `plan` and `epic`; `system --by` takes `model|role`. The three `--by` options declare no `completionCandidates`, so the generated script (`AutoComplete.bash`) offers nothing where the console offers two values, and the values exist a second time in the options' description text.
- Expected: the values of an option are declared once, on the option, and both completions read them there.
- Why: `doc/design/terminal-client/04-console.adoc:324` "completion of verbs and options is computed from picocli's model of the commands"; `doc/design/terminal-client/01-commands.adoc:108` (`system … [--by model|role]`).
- Status: new
- Old id: none (baseline=none); ledger, by the reader's statement and not checked by a second look: CR2-318
- Second look: not needed (never a blocker or major)
- Reader: g05-8
- Cluster: C5

### CC-096 · minor · The console's own words are kept in five places that can drift
- Area: 7 completion, 1 command tree
- Where: console prompt, Tab on the empty line, `web ` Tab, `help <word>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/OperatorVerbs.java:34`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:56-59`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:173-178`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1166`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:640-644`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleWebVerbs.java:100-104`
- What the code does: the registered verbs come from one place (`OperatorVerbs.registered()`, the `subcommands` of `PmOperator`'s annotation). The console-only words do not: `CONSOLE_ONLY = List.of("exit", "help", "tui")`, the completer's `CONSOLE_DESCRIPTIONS` (the same three, by hand), `printVerbUsage` (`"exit".equals(verb) || "tui".equals(verb) || "help".equals(verb)`), the aliases `tui`/`!` in `dispatchCommand` and again in `normalizeVerb`, and `qr`/`copy`/`pair` in `ConsoleWebVerbs.run`. A word added to `CONSOLE_ONLY` alone completes with an empty description; `web ` Tab lists the verb's sub-commands and never `qr` or `copy`; `help !`, `help /` answer "not a command".
- Expected: one table of the console's own commands (word, alias target, description key, sub-words) that dispatch, help and completer read.
- Why: `doc/design/terminal-client/01-commands.adoc:163-173` (the list "In the console only"); `doc/design/terminal-client/04-console.adoc:270-272` (Tab completes verbs … lists the verbs).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g05-9
- Cluster: C5

### CC-097 · minor · Tab offers ids for five places only; a project's verbs and the sub-verbs of a plan or epic get none (staged: CR2-311, CR2-317)
- Area: 7 completion
- Where: console prompt, `project ` Tab, `project setup ` Tab, `plan pause ` Tab, `epic next ` Tab, `reports read ` Tab
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:263-274`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:190-203`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleWebVerbs.java:40`
- What the code does: `addLiveIds` names its verbs by hand: `answer`, `plan` (first word, or anywhere behind `plan resolve`), `epic` (first word), `reports open`. Project ids are offered only as the value of `--project`. Behind `plan resolve <id>` the plan ids are offered again for every later word.
- Expected: an id is offered wherever the command model has an id parameter.
- Why: `doc/design/terminal-client/04-console.adoc:271` "completes verbs, options, aspects, and the ids of questions, projects, plans, epics and reports".
- Same pattern, found by another reader (x1-picocli-tree, The console completes ids only directly behind `answer`, `plan`, `epic`, `plan resolve` and `reports open`, and does not know `web copy`): `addLiveIds` is a chain of comparisons with verb names: ids are offered for `answer` and `epic` when nothing follows the verb, for `plan` when nothing follows or the second word is `resolve`, and for `reports open`. Behind a sub-verb that takes an id (`plan pause|start|cancel|report|settings`, every `epic` sub-verb, `project …`) only options are offered; project ids are offered as the value of `--project` only. The console's own `web copy [ssh]` is not in the picocli model and is not added, so `web ` + Tab lists the six registered sub-verbs without it.
- Status: new
- Old id: none (baseline=none); ledger, by the reader's statement and not checked by a second look: CR2-311, CR2-317
- Second look: not needed (never a blocker or major)
- Reader: g05-10, x1-picocli-tree-16
- Cluster: C5

### CC-098 · minor · Tab reads the runtime on the reading thread with no bound
- Area: 7 completion, 10 JLine
- Where: console prompt, `answer ` Tab, `plan ` Tab, `epic ` Tab, `--project ` Tab while the runtime accepts a connection and does not answer
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:435-445`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:447-468`
- What the code does: `readJson` and `needsItems` call `context.runtime(false).send(…)` directly, `needsItems` for every page. Every other read of the console is wrapped in `EntryFlow.bounded(…, refreshBound, …)` (5 s; `PmConsole.java:599`, `:881`, `:1601`); the completer's are not, and they run inside the widget, under the line reader's lock, so the event thread's `printAbove` waits as well (JLine 4.7.1 `src/LineReaderImpl.java:926-946`).
- Expected: a completion read has the bound the console's other reads have and offers the verbs when it runs out.
- Why: the console's own rule at `PmConsole.java:138` ("How long one refresh of the badges may take"); `doc/design/terminal-client/04-console.adoc:194` "While the runtime cannot be reached … the typed text stays".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g05-11
- Cluster: C5

### CC-099 · minor · The console never closes the terminal it created
- Area: 10 JLine (life cycle)
- Where: `pm-operator` without a verb, on every way out
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:223-316`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:124-125`
- What the code does: `run()` takes `context.createTerminal()` and returns `0` without `terminal.close()`; `PmOperator.call()` returns that code. `runFullScreen` beside it closes its terminal when it owns it (`PmOperator.java:158-164`), and `OperatorContext.TerminalLease` exists for this. The `try`/`finally` of `run()` starts at line 307, so an `IOException` of the entry flow (line 283) leaves `setConsoleActive(true)` set. The terminal's state is restored only by JLine's shutdown hook when `main` calls `System.exit`; the Javadoc of `stopAndJoin` (line 331-332, "before the caller closes the terminal") describes a caller that does not exist. The window title the console set is not taken back on any path.
- Expected: the console closes the terminal it opened, in a `finally` that covers the entry flow too.
- Why: JLine 4.7.1 `terminal.md:191` "Always close the Terminal when you're done with it"; `src/PosixSysTerminal.java:180` (`ShutdownHooks.add(closer)`, the only thing that restores it today); `doc/design/terminal-client/04-console.adoc:209-210` "takes the terminal back in a `finally`".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g05-12
- Cluster: C5

### CC-100 · minor · The window title is written from the event threads past the line reader (staged: PLAN-UI3-20, deliverable 5)
- Area: 10 JLine (threads)
- Where: console, any event that refreshes the badges while the prompt is drawn or a view is open
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1622-1624`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:2091-2095`, `pm-operator/src/main/java/de/planmarshall/operator/TerminalTitle.java:73-75`
- What the code does: `refreshBadgesNow` runs on `pm-console-sse` and `pm-console-resync` and ends in `terminal.writer().write(OSC … BEL); flush()`. Nothing takes the reader's lock, and the notice buffer of a full-screen view is not asked, so the sequence can land between two writes of a redraw. `TerminalNotifier.send` (line 1858) is called the same way.
- Expected: one writer at a time: what another thread sends goes through the reader's lock or is held while a view draws.
- Why: `doc/design/terminal-client/04-console.adoc:321` "one thread reads; the thread of the event stream only prints above the prompt and redraws it"; JLine 4.7.1 `src/LineReader.java:29-33` (only `printAbove` may be called from another thread).
- Status: new
- Old id: none (baseline=none); ledger, by the reader's statement and not checked by a second look: PLAN-UI3-20, deliverable 5
- Second look: not needed (never a blocker or major)
- Reader: g05-13
- Cluster: C5

### CC-101 · minor · The notice of a decision builds its command by hand
- Area: 1 command tree (one derivation)
- Where: a `decision.opened` event at the prompt
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:613`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:647`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:735-741`
- What the code does: holds and waits take their command from `OverviewFormatting.needsItemCommand` (`command(…)`, "The one derivation"); a question and a waiver do not: `noticeLine(…, "answer " + id, style)` with the bare id of the event. `needs` prints `answer <scope>/<id>` for the same item where two scopes share the id.
- Expected: the notice prints the command `needs` prints for the item.
- Why: `doc/design/terminal-client/04-console.adoc:127` "The command in the last column is one derivation: the pushed notice prints it, `needs` prints it beside each item … never a second reading of the item: a decision always by its address across scopes".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g05-14
- Cluster: C5

### CC-102 · minor · Literal fallbacks in notices, one of them a command that cannot work
- Area: 6 texts
- Where: an event that names no id, no scope or no plan
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:603`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:641`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:846`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:1005`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:1289`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:1338`
- What the code does: `textOr(payload, ID, "Q-???")` and `"WR-?"` become the id and the command (`→  answer Q-???`); `"plan"` and `"plan-marshall"` stand in for a missing scope in both languages. `formatReportNotice` puts `String.valueOf(event.getOrDefault(SCOPE, …))` and `String.valueOf(event.get("plan"))` on the line, which is a map's `toString` when the runtime nests the scope (staged: CR2-321, CR2-322).
- Expected: a value the event does not carry is the catalogue's word (`common.unknown`), and an item without an id gets `questions` as its command, as the table says.
- Why: `doc/design/terminal-client/04-console.adoc:54` "`answer <id>`; `questions` where the item's link names no decision"; `:45` "(`operator.console.notice.line` and its variants)".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g05-15
- Cluster: C5

### CC-103 · minor · Values of one-line notices are not all reduced to one line
- Area: 12 output safety
- Where: `device.paired` with a fresh code, `web pair` refused, a `fresh_code` event
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:2080-2087`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleWebVerbs.java:168-170`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:874-875`
- What the code does: the refusal's reason goes through `TerminalSanitizer.sanitize`, which keeps line feeds, into the one-line texts `operator.console.code_failed*`; the runtime's `code` and `valid_until` of a `fresh_code` event likewise; `pairing.code()` and `pairing.url()` go into `operator.console.new_code_above` and `operator.console.url_indent` as they are.
- Expected: `sanitizeLine` for every value of a one-line notice.
- Why: `doc/design/terminal-client/04-console.adoc:307` "Every value of a notice fills one place of its one line, and a line break in it becomes a space, so no text of it starts at the beginning of a terminal line".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g05-16
- Cluster: C5

### CC-104 · minor · A lifecycle state this version does not know prints a catalogue key and the wire word
- Area: 6 texts
- Where: greeting, Enter on the empty prompt, the prompt, with a runtime that reports another `lifecycle_state`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleStatusBlock.java:183-187`, `pm-operator/src/main/java/de/planmarshall/operator/ConsolePrompt.java:79-90`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1714-1720`
- What the code does: `MessageCatalogue.format(locale, "operator.console.state." + state, …)` returns the key itself for a state without a text, so the status block reads `pm-mcpd 0.9.1 operator.console.state.<word>`. The prompt puts the lower-cased wire word into `operator.system.badge` (`other {{state}}`) without `TerminalSanitizer`.
- Expected: the catalogue's word for an unknown state, never the key or the wire word.
- Why: `doc/design/terminal-client/04-console.adoc:25` (the prompt's states are `[stopping]`, `[upgrading]`, `✗ reconnecting`); `:122` "never the wire word a newer runtime sent".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g05-17
- Cluster: C5

### CC-105 · minor · `bundle_drift` of the design has no kind, no badge and no command
- Area: design against the code
- Where: a `needs_operator` item of kind `bundle_drift`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConsolePrompt.java:137-152`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:588-590`, `pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorKind.java:21-40`
- What the code does: the enum ends `CLEANUP_DUE`, `OTHER`; the two exhaustive switches have no such case, and no key `operator.console.badge.bundle_drift` exists in `pm-api/src/main/resources/messages/`. The item is read as `other`: badge "another reason", command `plans`.
- Expected: the row of the design, or the design marks the kind as an open item.
- Why: `doc/design/terminal-client/04-console.adoc:111-114` (`! Update  claude · bundle outdated  →  harness update claude`, `operator.console.badge.bundle_drift`), `:127` "`bundle_drift` in the closed list", `:425-427`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g05-18
- Cluster: C3

### CC-106 · minor · Code no call reaches: the masked secret read and the earlier notice blocks
- Area: 12 Java rules
- Where: no call in `pm-operator/src/main`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:2151-2153`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:110-334`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:891-898`, `pm-operator/src/main/java/de/planmarshall/operator/ChatStreamFollower.java:782-786`
- What the code does: `public static String readPassword(LineReader, String)` reads a secret with `readLine(…, '*')` into a `String` and takes its environment from `System.getenv()` instead of the context; nothing calls it. The public `formatQuestion`, `formatWaiverRequest`, `formatHoldNotice` and `formatOperatorWait` render the multi-line notice blocks the one-line notice replaced; only tests call them. `enqueue` handles a refused `offer` of an unbounded `LinkedBlockingQueue`.
- Expected: removed; a secret is never read through `readLine`.
- Why: `doc/design/terminal-client/04-console.adoc:323` "read character by character … into a `char[]` …, never through `LineReader.readLine`, whose result is a `String` that cannot be cleared"; `:45` "A notice is one line"; `CLAUDE.md` "Pre-1.0: no deprecation cycles, no backward-compatibility shims".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g05-19
- Cluster: C9

### CC-107 · minor · The leave key of the chat's writing prompt is a literal in Java, twice
- Area: 6 texts
- Where: `plan chat <id>`, while the role writes
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ChatStreamFollower.java:812-814`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:1334-1339`
- What the code does: the key shown is `locale…startsWith("de") ? "v" : "q"`, and the line is tested by `ChoicePrompt.isLeave` with the same two letters written again; the stop key beside it comes from the catalogue (`operator.actions.key.stop`).
- Expected: the leave key is a catalogue text like the stop key, read in one place.
- Why: `doc/design/terminal-client/01-commands.adoc:264` "The key of a prompt is a mnemonic of its label and therefore a text: it comes from the catalogue with the label and follows the language".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g05-20
- Cluster: C2

### CC-108 · minor · Refusals of the action, hold, review and plan-settings dialogues go to stdout when the verb runs as one shell command
- Area: 5 refusals and exit codes
- Where: `plan <act>`, `plan resolve`, `epic review`, `epic watches`, `config <aspect> --plan`, `epic next` … as one shell command
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/WorkActionDialogue.java:77`, `pm-operator/src/main/java/de/planmarshall/operator/HoldDialogue.java:69`, `pm-operator/src/main/java/de/planmarshall/operator/ReviewDialogue.java:78`, `pm-operator/src/main/java/de/planmarshall/operator/PlanSettingsDialogue.java:61`
- What the code does: the four dialogues take one `PrintWriter out` and build `new StartPrompt(context, out, locale, noInput)`, whose constructor is `this(context, out, out, locale, noInput)` (`StartPrompt.java:62-63`), so the error writer is the output writer. The refusal lines are then printed with `prompt.line`/`prompt.raw` and the run ends with `1`, for example `WorkActionDialogue.java:164-167` (`operator.actions.refused`), `:170-173` (`control.action.disabled`) and `HoldDialogue.java:175` (`operator.hold.refused`). Only `StartDialogue` uses the two-stream constructor and `refusalLine`.
- Expected: the refusal that ends the verb is written to the verb's stderr.
- Why: `doc/design/terminal-client/03-dialogues.adoc:296`: "Every refusal of a verb run as one shell command goes to stderr, the runtime's and the local ones alike, and stdout carries none of it".
- Reach: `EpicCommand.java:963` → `ReviewDialogue.run(context, out, …)`; `ConfigCommand.java:1529` → `PlanSettingsDialogue.run(context, out, …)`; `WorkActionDialogue.java:108` → `HoldDialogue.run(context, out, …)`.
- Status: new
- Old id: none (baseline=none)
- Second look: lowered from major: The four constructors use the `StartPrompt` constructor that sets `err = out` (`StartPrompt.java:62-64`), and the local refusals that end the verb with `1` are printed with `prompt.line`, which writes to `out` (`WorkActionDialogue.java:164-173`, `StartPrompt.java:140-143`); `03-dialogues.adoc:296` says what the claim quotes. The verbs run only behind the operator gate or `isInteractiveTerminal` (`EpicCommand.java:811`, `EpicCommand.java:962`, `OperatorGate.java:93`, `OperatorContext.java:193` on `System.console()`), so stdout is the terminal whenever the line is printed and the operator sees the refusal either way: a deviation without a visible effect today. That `System.console()` is absent when stdout is redirected is the JDK's behaviour, stated from knowledge and not read in source here.
- Reader: g06-root-dialogues-2
- Cluster: C6

### CC-109 · minor · `--description -` reads `System.in` to its end and closes it, also inside the console
- Area: 10 JLine / 12 Java
- Where: `plan add --description -` (also `epic add`, `recipe run`), as a shell command and typed at the console prompt
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:1444`, `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:1443-1457`
- What the code does: `readStandardInput` wraps `System.in` in a `BufferedReader` inside try-with-resources (`try (var reader = new BufferedReader(new InputStreamReader(System.in, …)))`) and reads until `readLine()` returns `null`. The block closes `System.in`, a stream the dialogue does not own, and nothing asks whether a terminal or the console's line reader is reading the same input. No place distinguishes the console from a shell command (`StartAnswers.STDIN` is read at one place only, line 1310).
- Expected: standard input is read without closing it, and `-` is refused where the input is the terminal the console reads.
- Why: java-core review rule (resources): a stream is closed by its owner; `doc/design/terminal-client/18-starting.adoc:38`: the verbs "run in the console or as one shell command", so the path is reachable in the console. What the console's terminal does after the close was not run (see For the other kind).
- Reach: `StartDialogue.run` → `execute` → `start` → `prepareAnswers` line 1310-1311.
- Status: new
- Old id: none (baseline=none)
- Second look: reproduced; main run set minor from major: the review before filing: the rule is a review rule of the skill without a quoted place, and what the console's terminal does after the close was not run or traced; the console case stands under For the other kind
- Reader: g06-root-dialogues-6
- Cluster: C6

### CC-110 · minor · Under `--no-input` the client answers "copy or move" itself
- Area: principle (README.adoc:21) / 5 exit codes
- Where: `plan add --document <path> --no-input` without `--copy` or `--move`, the machine's `sources.documents_mode` being `ask`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:640`, `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:638-641`
- What the code does: `if (!prompt.asks()) { mode = "copy"; }` and then `state = act("documents_mode:" + mode, Map.of())` (lines 639-645). The state is a choice the runtime asks; the client sends an answer the operator did not give.
- Expected: the run stops at the state with exit `3` and the line naming `--copy | --move`.
- Why: `doc/design/terminal-client/03-dialogues.adoc:301`: "`--no-input` never asks: a choice state answered by the arguments is passed, the first one that is not ends the run with exit code `3`"; `doc/design/terminal-client/18-starting.adoc:34-35`: "`--copy | --move` the answer to copy or move, for this run, where the machine's sources.documents_mode is ask".
- Reach: `step()` → `documentsMode()` line 636.
- Status: new
- Old id: none (baseline=none)
- Second look: lowered from major: `documentsMode` sets `mode = "copy"` when no flag answers and the prompt may not ask (`StartDialogue.java:636-645`), against `03-dialogues.adoc:301` and `18-starting.adoc:34-35`, which say what the claim quotes. The answer taken is the preselected, non-destructive one (`18-starting.adoc:111`), the source line then says `copied`, and nothing is lost or misstated: the run goes on where it should stop with `3`, a deviation at one place that misleads nobody.
- Reader: g06-root-dialogues-9
- Cluster: C6

### CC-111 · minor · Keys of links are literals in the code, not texts of the catalogue
- Area: 6 texts
- Where: every dialogue of this list
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:822`
- What the code does: the leave key is `locale…startsWith("de") ? "v" : "q"` at `EntryFlow.java:553`, `StartDialogue.java:1387`, `EpicDecompositionDialogue.java:253`, `HoldDialogue.java:323`, `ReviewDialogue.java:550`, `PlanSettingsDialogue.java:323`, `WorkChatDialogue.java:1604`; yes/no is `"j, n" : "y, n"` at `WorkChatDialogue.java:1126`. `StartDialogue` compares with `"e"` (822), `"o"` (574), `"2"`/`"a"` (657, 660), `"b"` (1088, 1111), `"n"` (1186), `"t"`/`"b"`/`"x"` (1238-1246); `EpicDecompositionDialogue.java:98-114` holds `+ r k e b i x`; `EntryFlow.java:542-546` holds `h`/`w`. The German prompts print the same letters (`start.ready.prompt` "e) bearbeiten", `start.decomposition.plan_prompt` "b) zurück"), while the catalogue's keys of the same relations are `operator.key.edit=i`, `operator.key.back=z`, `operator.key.keep=b`.
- Expected: each key is read from `operator.key.<relation>` (as `ReviewDialogue` and `askProposal` do), so a relation has one key per language.
- Why: `doc/design/terminal-client/03-dialogues.adoc:40`: "The key of a link relation is a text of the catalogue (`operator.key.<relation>` …), one letter, the mnemonic of its label in the interface language; within one language a relation has the same key in every state that offers it."
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-10
- Cluster: C2

### CC-112 · minor · Yes/no confirmations take Enter and any other input as a silent "no"
- Area: 5 refusals and exit codes
- Where: the confirmation of a hold act that cannot be undone, `f) finish` of a review
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/HoldDialogue.java:374`
- What the code does: `if (!Answers.isYes(answer)) { return null; }` at `HoldDialogue.java:363` and `:374` and `ReviewDialogue.java:728`: Enter, a typo and the leave key all end the question without a line. `EntryFlow.askConnectWebApp` (lines 368-383) and `WorkChatDialogue.confirmAndStartNew` (lines 1113-1121) do it as the design asks.
- Expected: Enter prints `Type y or n.` and asks again; an input that is not offered is answered with one line and the same prompt.
- Why: `doc/design/terminal-client/03-dialogues.adoc:229`: "`Enter` alone prints `Type y or n.`"; `:53`: "An input the state does not offer is answered with one line … and the same prompt; nothing is sent."
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-11
- Cluster: C2

### CC-113 · minor · `q` leaves the hold and the review without the line that Ctrl+C prints; `--no-input` ends a hold with 3 and no line
- Area: 5 refusals and exit codes
- Where: `plan resolve <plan_id>`, `epic review <epic_id>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/HoldDialogue.java:111`
- What the code does: `catch (StartPrompt.StartLeftException _) { return 0; }` (`HoldDialogue.java:111-113`, `ReviewDialogue.java:106-108`) and the leave key at the act prompt returns `null` (`HoldDialogue.java:329-331`, `ReviewDialogue.java:237-239`); only the `InterruptException` branch prints `operator.dialogue.label.hold` / `operator.actions.review.left`. `HoldDialogue.java:106-107` returns `EXIT_MISSING_INPUT` without naming what was needed, where `ReviewDialogue.java:99-102` and `StartDialogue.printMissing` print it.
- Expected: one "Left …" line on both ways, and the missing choice named under `--no-input`.
- Why: `doc/design/terminal-client/03-dialogues.adoc:43`: "says so in one line on both ways (`Left <dialogue>. Nothing was sent.`; a review says that what was decided stays)"; `:301`: "its state printed and one line naming the option that answers it".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-12
- Cluster: C6

### CC-114 · minor · The client keeps its own lists of what an act is and when a proposal may come
- Area: principle (README.adoc:21)
- Where: hold acts, `plan resolve`, the chat of a running plan
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/HoldDialogue.java:413`
- What the code does: `irreversible(act)` is `ends(act) || GIVE_UP_REMOVAL || CANCEL_RUN` (`HoldDialogue.java:412-414`); an act the runtime offers and that is not in this list is sent without the confirmation. `WorkActionDialogue.HOLD_ACTS` (lines 58-60) is a fixed set that decides whether an act is routed to the hold; an act outside it ends in `operator.actions.refused`. `WorkChatDialogue.proposalMayCome` (lines 1168-1174) repeats the engine's revision window (`!"execute".equals(phase) && !"finalize".equals(phase)`) to print `operator.actions.chat.no_proposal`.
- Expected: the hold's offered acts and their "cannot be undone" mark, and whether the role may propose, are read from what the runtime reports.
- Why: `doc/design/terminal-client/README.adoc:21`: "The client holds no step order and no rule of its own: it renders the state the runtime reports, offers its links, and sends the link the operator picks"; `doc/design/terminal-client/19-actions.adoc:368` lists nine acts that confirm first, the code's list has five.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-13
- Cluster: C6

### CC-115 · minor · A later decomposition run prints the step counter `[3/3]`
- Area: principle / design
- Where: `epic decompose <epic_id>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/EpicDecompositionDialogue.java:385`
- What the code does: `show` always prints `text("start.step.counter", Map.of("step", 3, "total", 3))`; `WorkActionDialogue.decompose` (lines 486-489) opens the same dialogue for the later run and gives it no way to leave the counter out.
- Expected: no counter outside the start.
- Why: `doc/design/terminal-client/18-starting.adoc:427`: "A later run has no step counter".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-14
- Cluster: C6

### CC-116 · minor · Agreeing to a decomposition can end or repeat without a reason
- Area: 5 refusals and exit codes
- Where: Enter at the cut of `epic add` step 3 or `epic decompose`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/EpicDecompositionDialogue.java:264`
- What the code does: `agree()` returns `null` (the dialogue's "done") when `api.checkDecomposition` answers `null` (lines 263-266), printing nothing; when `api.commit(…)` answers `null` it returns the checked cut (lines 267-272), which is shown again with no line saying that the commit did not happen.
- Expected: both cases say what the runtime answered.
- Why: `doc/design/terminal-client/03-dialogues.adoc:296`: "A refused request is printed as a `✗` line with the text of its error code".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-15
- Cluster: C6

### CC-117 · minor · Plan settings: a second conflict, a retry that came too late and an unknown group end without a line
- Area: 5 refusals and exit codes
- Where: `config <aspect> --plan <plan_id>`, `plan settings <plan_id>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PlanSettingsDialogue.java:230`
- What the code does: in `conflict()` the retry prints its cause only for `!again.result().conflict() && again.result().restoreState() == null` (lines 230-233); a second conflict and a `restoreState` return the record silently and the value is asked again. `execute` returns `0` without a line when `valuesOf(settings, chosenGroup)` is empty (lines 100-103), which `normalizeGroup` (lines 347-355) produces for a group it does not know.
- Expected: each of the three says what happened (`common.conflict.changed`, `control.settings.too_late`, a refusal of the group).
- Why: `doc/design/terminal-client/03-dialogues.adoc:296` (a refused request is printed); `:53` (an input the state does not offer is answered with one line).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-16
- Cluster: C6

### CC-118 · minor · Runtime texts printed without the control-sequence strip in the action and settings dialogues
- Area: 7 output safety
- Where: `plan <act>` refused or disabled, `plan settings`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/WorkActionDialogue.java:171`
- What the code does: `availability.reason()` (lines 171-172), `actions.state()` (line 165) and `actions.epicId()` (line 257) go into catalogue texts as they came; `PlanSettingsDialogue.java:260-261` returns `answer.refusalReason()` unchanged and `:144` prints `value.origin()`. `StartPrompt.line` and `raw` (`StartPrompt.java:128-153`) do not strip. The same classes strip elsewhere (`OutputSafety.stripControlSequences` in `HoldDialogue.java:176`, throughout `WorkChatDialogue`).
- Expected: every runtime string passes `OutputSafety.stripControlSequences` before it is printed.
- Why: `doc/design/terminal-client/04-console.adoc:307`: "Every text that comes from the runtime and may come from a model or a repository … is printed only after every control character and terminal sequence … has been removed or shown as a visible placeholder."
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-17
- Cluster: C6

### CC-119 · minor · The web consent reads with the line reader on a dumb terminal, which the where prompt beside it avoids
- Area: 10 JLine
- Where: `pm-operator` after an onboarding completed in the terminal, `TERM=dumb`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java:364`
- What the code does: `askConnectWebApp` always calls `reader.readLine(…)` (line 364). `readWhereLine` (lines 474-482) switches to `readDumbLine` on a dumb terminal, and its comment says why: "JLine's line reader would be killed by the line discipline's `Ctrl+C` signal" (lines 486-488). One of the two is wrong: JLine 4.7.1 registers its INT handler before it looks at the terminal type (`library/jline-4.7.1/src/LineReaderImpl.java:703`, `previousIntrHandler = terminal.handle(Signal.INT, …)`, the `if (!dumb)` block starts at line 711).
- Expected: both prompts of the entry read by the same rule.
- Why: the code's own stated rule ("the shared dumb rule", `EntryFlow.java:486`); JLine 4.7.1 `LineReaderImpl.readLine`, lines 700-711.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-18
- Cluster: C6

### CC-120 · minor · After the onboarding dialogue the badges are formatted in the locale of the start, not the dialogue's
- Area: 8 context
- Where: `pm-operator`, `h) here`, language changed in step 1
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java:575`
- What the code does: `refreshedAfterDialogue` takes `var loc = context.clientEnvironment().locale();` while its caller holds `activeLocale` and passes it to `askConnectWebApp` and `openWebAccess` (lines 321-324).
- Expected: one locale for everything printed after the dialogue.
- Why: the caller's own parameter `activeLocale`; `doc/design/terminal-client/03-dialogues.adoc:40` ("in the interface language").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-19
- Cluster: C6

### CC-121 · minor · English literals as the message of exceptions that can reach the operator
- Area: 6 texts / 12 Java
- Where: a terminal that cannot be opened, an unreadable standard input, an unknown start state, a bounded read
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java:422`
- What the code does: `throw new IllegalStateException("cannot open the terminal: " + e.getMessage(), e)` (`StartPrompt.java:422`), `"cannot read standard input: "` (`StartDialogue.java:1455`), `"unknown start state: " + reached` (`StartDialogue.java:287`); `IOException` texts at `EntryFlow.java:1016`, `1020`, `1023`, `1030`, `1065`, `1069` and `RuntimeActDialogue.java:352`, `357`. Callers that show a failure use `OperatorRefusedException.screenText(e, locale)` or `e.getMessage()`.
- Expected: a catalogue text, or an exception type the handler maps to one.
- Why: `doc/design/terminal-client/03-dialogues.adoc:296`: "A local condition (a refused check, or an answer the client cannot read) prints its own text" from the catalogue.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-20
- Cluster: C6

### CC-122 · minor · The project and plan selectors stop after three answers that name nothing
- Area: 5 refusals and exit codes
- Where: `--project ?`, `--plan ?`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ProjectSelector.java:67`
- What the code does: `MAX_ATTEMPTS = 3`; both loops (`for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++)`, lines 459 and 755) end with the failure code after the third `operator.…select.invalid` line, and the verb exits `1` with no line saying that the selection was given up.
- Expected: the same prompt again, until an answer or the leave key.
- Why: `doc/design/terminal-client/03-dialogues.adoc:53`: "An input the state does not offer is answered with one line … and the same prompt; nothing is sent." The exit-code table (`01-commands.adoc:302`) names a third-answer end only for `credentials set` and `credentials rotate`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-21
- Cluster: C6

### CC-123 · minor · The dependency of a decision part is read out of the runtime's English sentence
- Area: 6 texts / 8 context
- Where: a decision with dependent parts
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/DecisionText.java:38`
- What the code does: `Pattern.compile("depends on part (\\d{1,9}): (\\S.*)")` is matched against the wire text; a match is printed through `decision.part.depends_on`, anything else "the runtime's own text where its form is another one" (lines 93-99), English in a German interface.
- Expected: the part number and the answer as fields, or a message key with arguments as the chat's narrative lines carry them.
- Why: `doc/design/terminal-client/README.adoc:21` (the client renders what the runtime reports and holds no rule of its own); the rule that every text comes from the catalogue.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-22
- Cluster: C6

### CC-124 · minor · A run with `--no-input` opens a terminal and a line reader for the width of a list
- Area: 10 JLine
- Where: `plan add --local-changes --no-input`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:450`
- What the code does: `printPreview` and the wrap helper call `prompt.reader().getTerminal().getColumns()` (lines 450, 494). `StartPrompt.reader()` builds `LineReaderBuilder.builder().terminal(context.createTerminal()).build()` on first use and never closes it (`StartPrompt.java:416-427`, the recorded decision "PLAN-94 D5(b)"), so a run that may not read creates a terminal for a number.
- Expected: the width comes from the context without a reader.
- Why: `doc/design/terminal-client/03-dialogues.adoc:301`: "`--no-input` never asks"; the recorded decision covers a dialogue that asks, not one that only measures.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-23
- Cluster: C6

### CC-125 · minor · Values of the runtime reach a prompt without the control characters removed
- Area: 5 / output safety (04-console)
- Where: a state of the onboarding or of a project's setup whose link has a list parameter without `enum` (`harnesses`, `models`, `roles`), or a parameter without a catalogue label, or a link `change:<aspect>` without one
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:1001-1009`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:1082-1088`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:903-911`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:1674-1680`
- What the code does: `askToggle` takes the options from the state's facts (`factList`, the fields `id`, `name`, `value`, … of each item) and `togglePrompt` appends them as they are (`.append(" ").append(options.get(i))`); the string is the prompt of `readPromptedLine`. `fieldLabel` returns the raw parameter name where the catalogue has no label (`return name;`), which `askScalar`, `askInt` and `askPlainList` print as the prompt. `label` puts the part of a link id behind `change:` into the prompt when no key names it. None of the three passes `TerminalSanitizer`; the content lines of the same class do (lines 1343, 1417, 1457). The raw name also contradicts the class comment, lines 54-55: "a field without a label is not printed".
- Expected: every value of the runtime in a prompt is printed after the control characters and sequences are removed, as in the content.
- Why: `doc/design/terminal-client/04-console.adoc:307` "Every text that comes from the runtime and may come from a model or a repository … is printed only after every control character and terminal sequence … has been removed … This holds for the notices, the dialogues, the notification payloads, and the window title alike".
- Reach: `StateDialogue.ask` line 654 → `readParams` → `askParam` (line 827-843), from every caller of `StateDialogue.run()`.
- Status: new
- Old id: none (baseline=none)
- Second look: lowered from major: the facts hold: the options of `factList` (`StateDialogue.java:1001-1009`, `:1136-1156`) go into `togglePrompt` (`:1082-1088`), a parameter name without a catalogue label (`:903-911`) and the aspect of a `change:` link (`:1674-1680`) into a prompt without `TerminalSanitizer`, which the same class applies elsewhere (`:728`, `:1417`). On a terminal the prompt passes JLine's `AttributedString.fromAnsi` (`LineReaderImpl.java:1425-1426`, `:4701-4702`), whose `ansiAppend` discards CSI, OSC and the other string sequences (`AttributedStringBuilder.java:641-880` of the tag 4.7.1) and keeps only SGR styles, C0 characters and the invisible Unicode characters; link ids and parameter names are identifiers of the runtime, not text of a model or a repository (`04-console.adoc:307`). A deviation from the rule without a visible effect with the values served today.
- Reader: g07-8
- Cluster: C6

### CC-126 · minor · A flat state gets its last link as the `Enter` default
- Area: the principle of the design (no rule of its own)
- Where: a state body without the `operator` envelope whose `links` is an object and marks no link `preselected`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:1949-1952`
- What the code does: `flatLinks` replaces the last link with a copy marked `preselected` when none is, so `Enter` sends a link the runtime did not propose. A flat state with `yes` and `no` is caught by `isConsent`; any other is not. The test `StateDialogueTest.java:223` pins it.
- Expected: `Enter` takes only a link the runtime marks; without one it asks again.
- Why: `doc/design/terminal-client/03-dialogues.adoc:39` "*`Enter` alone* takes the primary link, which is the preselection: the proposal of the state as it stands."
- Reach: not confirmed: every body of the mock carries the `operator` envelope with its array, which `fromJson` prefers (line 1804-1805).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-9
- Cluster: C6

### CC-127 · minor · The client holds tables about states that the runtime does not report
- Area: the principle of the design (no step order and no rule of its own)
- Where: every `StateDialogue` run; `config <aspect> --yes`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:196-199`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:1753-1756`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:1763-1787`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:1830-1848`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:762-770`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:689-706`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java:301-312`
- What the code does: a state is final by its id (`onboard.completed`, `project.completed`) beside its kind; the step of a project state comes from the map `PROJECT_STEP_BY_STATE` and an unknown state is filed under the step "done" (`getOrDefault(id, DONE)`); `github.` and `sonar.` states are filed under providers; the step number is computed (`completed + 1`, `1` for a project, `0` for `onboard.mode` and `auto.`); a consent is recognised by the link ids `yes`/`no` and a fact `kind`; the fields asked for a speech method are chosen by the method, not read from the link's parameters; `--yes` answers every state whose id contains `confirm` or ends in `.reconfigure`.
- Expected: what a state is and where it belongs comes from what the runtime reports; a state the client does not know is shown without a step, not under "Done".
- Why: `doc/design/terminal-client/README.adoc:21` "The client holds no step order and no rule of its own: it renders the state the runtime reports, offers its links, and sends the link the operator picks".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-10
- Cluster: C6

### CC-128 · minor · English words stand in catalogue sentences as "what is needed"
- Area: 6 Texts
- Where: `project add --no-input`, `project setup --no-input`, `config <aspect> --no-input`, in German too
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:430`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:520`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:530`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:542`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:398`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:454`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:500`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:526-529`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:872-876`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:928`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java:250`
- What the code does: the `need` of a `MissingInputException` is a literal (`"a choice"`, `"consent"`, `"multi-selection"`, `"choice"`) or the label of the preselected choice. The callers put it into a catalogue text: `project.add.no_input` gives `Die Projekteinrichtung braucht consent bei "…"`, `operator.config.needs_choice` gives `Needs a choice: a choice`.
- Expected: what is needed is a text of the catalogue or the option that answers the state; for a consent `--consent <kind>`.
- Why: `doc/design/terminal-client/03-dialogues.adoc:301` "one line naming the option that answers it …, or for a consent the `--consent <kind>` that gives it"; `ProjectCommand.java:332-333`, `:487-488` and `ConfigAspectRun.java:233-234` print it.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-11
- Cluster: C6

### CC-129 · minor · The dialogues count characters where the views count cells
- Area: 11 The width of a character in one place
- Where: every list prompt with consequences, the keyed bar, the content of a state
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:685`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:689`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:715-728`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:758`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:802-804`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:806-821`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:1280-1295`
- What the code does: `printKeyedBar`, `chunk`, `labelWidth`, `pad` and both `wrap` methods measure with `String.length()`. `PromptWrap` of the same package measures with `TuiLayout.displayWidth` (`PromptWrap.java:118-120`), which counts cells with `WCWidth.wcwidth` per code point (`tui/TuiLayout.java:290-298`). `ChoicePrompt.statePrompt` (line 1160) therefore wraps by cells and `printKeyedBar` of the same class by characters. `chunk` cuts at a `char` index (`rest.substring(0, cut)`), which splits a surrogate pair when a part has no space within the width. `StateDialogue.wrap` and `ChoicePrompt.wrap` are the same method twice.
- Expected: one measure for a row, the one of `TuiLayout.displayWidth`.
- Why: the audit's area 11 ("the width of a character computed in one place") and `doc/design/terminal-client/03-dialogues.adoc:30` "*Content*: indented by two spaces, at most 80 columns".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-12
- Cluster: C8

### CC-130 · minor · An action or act the client does not know gets its wire name as label and the name of a catalogue key as mnemonic
- Area: 6 Texts / 19-actions
- Where: `plans`, `a` on a row, when the runtime lists an action without a case here (`kit`, a plans-at-once action, an epic's settings) or a hold names an act outside the thirteen of `HoldActs.label`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java:257`, `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java:278`, `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java:290-298`, `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java:165-167`, `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java:225-227`, `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java:234-236`, `pm-operator/src/main/java/de/planmarshall/operator/actions/HoldActs.java:73-75`, `pm-operator/src/main/java/de/planmarshall/operator/actions/HoldActs.java:82-88`
- What the code does: `default -> action` makes the wire name the label. `key()` formats `operator.actions.key.<name>`, and `MessageCatalogue.format` returns the key itself for a missing key (`pm-api/.../MessageCatalogue.java:250`), so the mnemonic is the string `operator.actions.key.kit`. Two entries with one mnemonic throw `IllegalStateException("mnemonic … collides …")` out of the builder; `cancel`, `abandon`, `end_plan`, `abort_plan` and `cancel_epic` all have `x`, so a list that names both `cancel` and `abandon` cannot be drawn. The design's acts _commit or restore_, _accept/refuse these changes_, _take it as the project's baseline_, _stage it again_, _drop it_, _give up the landing_ have neither label nor key here.
- Expected: an action without a text is left out or shown by a catalogue fallback, never with a key name as its key; a clash is a refusal the view shows, not an exception.
- Why: `doc/design/terminal-client/19-actions.adoc:91` "*Its mnemonics* are texts of the catalogue, `operator.actions.key.*`"; `:366` "The labels are the shared keys `control.hold.act.<act>`"; the menu of `:79-81` shows `p  Plans at once: 3` and `K  Kit…`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-13
- Cluster: C6

### CC-131 · minor · The leave key and the consent letters are literals of the code
- Area: 6 Texts
- Where: every dialogue
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:1309-1315`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:1325-1327`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:1334-1339`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:1428-1437`
- What the code does: `leaveKey` is `locale…startsWith("de") ? "v" : "q"`, `isLeave` accepts `q` in every language, `consentOffered` writes `"j, n"`/`"y, n"`, and `keepKey` falls back to `b`/`k`. The catalogue has no key for leaving (`operator.key.*` holds none; the text `operator.dialogue.consent.prompt_yn` spells `q) leave` itself), so the collision test of the keys cannot see it.
- Expected: the leave key is a text of the catalogue like every other key.
- Why: `doc/design/terminal-client/03-dialogues.adoc:57` "This table names the keys for reading; their values are texts of the catalogue, defined once with their texts …, and the collision test of the implementation checks the catalogue, not this table." The table lists `q`/`v` at line 158-161.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-14
- Cluster: C2

### CC-132 · minor · An epic answered with 200 is raised as a refusal after a search for a substring
- Area: 5 Refusals
- Where: `plans`, `a` on an epic; `epic <epic_id>`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java:855-861`
- What the code does: `if (response.status() != 200 || !response.bodyText().contains("\"workstreams\""))` throws `new OperatorRefusedException("epic", response)`: a body the client cannot read is reported as a refusal of the runtime with status 200, and whether it can be read is decided by a text search in the JSON.
- Expected: an answer the client cannot read prints the client's own text.
- Why: `doc/design/terminal-client/03-dialogues.adoc:296` "A local condition (a refused check, or an answer the client cannot read) prints its own text, never the runtime's unknown-code texts."
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-15
- Cluster: C6

### CC-133 · minor · A secret falls back to the echoing line reader when the prompt has no terminal
- Area: 10 JLine (a branch no call reaches)
- Where: `ChoicePrompt.readSecretLine` on a prompt built over a `StartPrompt` under `--no-input`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:1002-1020`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:1130-1138`
- What the code does: `terminal()` returns `null` for a start prompt under `--no-input`; `readSecretLine` then ends in `return readPromptedLine(label);`, which opens the line reader and reads with the echo on. The only caller, `StateDialogue.askSecret` (line 849), is reached after `askState`, which throws under `--no-input` first, so no call reaches the branch today. The method is public and checks nothing itself.
- Expected: a secret without a terminal is refused, never read with the echo on.
- Why: `doc/design/terminal-client/03-dialogues.adoc:54` "*A secret* … is read with the echo off, which is switched off before the prompt stands, and never enters the history."
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-17
- Cluster: C6

### CC-134 · minor · A waiting state without links ends an interactive dialogue as "missing input", in the console without a line
- Area: 5 Refusals
- Where: console onboarding when the runtime reports an `operator_wait` that offers no link
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:427-431`
- What the code does: `throw new StartPrompt.MissingInputException(frame.stateId(), "a choice", null)` is the exception of `--no-input`; `EntryFlow.java:615-617` and `PmConsole.runOnboarding` catch it together with `q` and print nothing, so the dialogue ends without saying why. `ConfigAspectRun.java:228-236` prints "The run stopped at a choice it was not given." though the run was interactive. `DialogueSafetyTest.java:237` pins the exit.
- Expected: the client says that the state offers nothing to answer here.
- Why: `doc/design/terminal-client/03-dialogues.adoc:296` "A local condition (… an answer the client cannot read) prints its own text".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-18
- Cluster: C6

### CC-135 · minor · The suspend handler and the loop both write the terminal: a frame can be drawn on the normal screen while the process is about to stop
- Area: 10 JLine
- Where: any full-screen view, `Ctrl+Z` or an external `SIGTSTP`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:429-442`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:409-427`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:132`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:347-369`
- What the code does: `suspendOnSignal()` runs on JLine's input or signal thread. It writes `exit_ca_mode`, restores the attributes, starts `/bin/kill` and, after `fg`, calls `display.reset()` on `activeDisplay`, a plain non-final field (`private @Nullable Display activeDisplay;`, 132) that the loop thread writes. Nothing stops the loop meanwhile: its `peek(POLL_MILLIS)` expires every 250 ms and `display.update(rendered, 0)` (579) then draws into the screen the handler has just left. `Display` is not written for two threads.
- Expected: only the loop thread draws; a signal only asks it to.
- Why: `doc/design/terminal-client/15-overview.adoc:668` "One thread draws: the events of the runtime only update the model and mark it changed, and the view's loop redraws". java-core `standards/java-concurrency.md:55`: "For anything else, use `AtomicBoolean` or higher-level constructs" (the field is shared between two threads and is neither).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g08-tui-3
- Cluster: C7

### CC-136 · minor · `suspendFor` enters the alternate screen again when the dialogue threw
- Area: 10 JLine
- Where: a dialogue opened from a view (`a`, `!`, a chat) that ends with an unchecked exception
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:721-729`
- What the code does: `try { task.run(); } finally { suspended.set(true); if (!stopping.get()) { resume(display); } }`. The `finally` sends `enter_ca_mode`, hides the cursor and sets the keypad mode on the exception path too; the exception then leaves `run()`, whose `finally` leaves the alternate screen a moment later.
- Expected: after an error in the dialogue the terminal stays on the normal screen until the view decides to draw again.
- Why: `doc/design/terminal-client/15-overview.adoc:636-637` "the view still restores the terminal in its `finally` and re-enters the alternate screen only on a normal return"; `doc/design/terminal-client/04-console.adoc:241` "An error in the dialogue leaves the terminal in the normal screen".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g08-tui-4
- Cluster: C7

### CC-137 · minor · Keys are bound in three places beside the registry, and the registry's arrow triggers are glyphs, not keys
- Area: 11 full-screen views (one registry)
- Where: every level; the actions menu; the filter bar
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java:123-129`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java:696-709`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:799-805`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:741-755`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:391-405`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:444-476`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java:485-487`
- What the code does: The registry declares `UP = Glyphs.ARROW_UP` ("↑"), `DOWN`, `LEFT`, `RIGHT` as triggers; the driver binds them literally (`map.bindIfNotBound(binding.action(), binding.trigger())`, 807), so they match the typed character `↑`, never the arrow key. The arrow, page and enter keys really come from a second list in the driver (`bindCapability(map, TuiKeyAction.BACK, InfoCmp.Capability.key_left)` and six more, 799-805), which `TuiKeyRegistry.validate` never sees. The menu's keys (`Esc`, `a`, `Enter`, `↑`, `↓`) are a third list (741-755) whose footer is the catalogue text `operator.actions.menu.footer` (TuiLayout 486), and `Ctrl+C`, `Ctrl+Z` and the filter's editing keys are compared by number in the loop (391, 396, 446-471).
- Expected: one declaration per key, which the binding, the footer and the help overlay all read.
- Why: `doc/design/terminal-client/15-overview.adoc:308-310` "Every level declares its bindings in one registry (`TuiKeyRegistry`); the footer is generated from it"; `:418-419` "every footer is built from the key registry; no level builds its own".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g08-tui-5
- Cluster: C7

### CC-138 · minor · The display width is computed by five hand-written loops in three classes (and three more outside the package)
- Area: 11 full-screen views (width in one place)
- Where: every drawn row and footer
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java:265-274`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java:290-299`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java:623-638`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java:953-968`, `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java:850-863`, `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java:989-1004`, `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java:146`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:881`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:962`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:988`
- What the code does: `TuiLayout.displayWidth` is the public function, yet `TuiLayout.truncate`, `endIndexForWidth` and `headToWidth` each walk the code points with their own `Math.max(0, WCWidth.wcwidth(codePoint))`; `RowLayout.headToWidth` is a character-for-character copy of `TuiLayout.headToWidth`, and `RowLayout.truncateText` repeats `TuiLayout.truncate`. All of them agree today (per code point, a negative width counted as 0, so a combining mark stays with its base and a wide glyph is never split), and they agree with `Display` as long as grapheme-cluster mode is off, which it is (no `setGraphemeClusterMode` in `pm-operator/src/main`).
- Expected: one function that measures and one that cuts, used by all.
- Why: `doc/design/terminal-client/15-overview.adoc:518-520` "A cell's display width is its number of columns, not its number of `char`s" is one rule; eight implementations change apart (JLine 4.7.1 `library/jline-4.7.1/advanced_grapheme-cluster-mode.md:7-17` names the case where per-code-point `wcwidth` and the terminal disagree).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g08-tui-6
- Cluster: C8

### CC-139 · minor · The filter bar waits 20 ms for the rest of an escape sequence, the levels 100 ms
- Area: 11 full-screen views (keys)
- Where: `/` in any level, then an arrow or page key on a slow link
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:479`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:505`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:55`
- What the code does: The key maps use `AMBIGUOUS_TIMEOUT_MILLIS = 100L` to tell a lone `Esc` from a sequence. The filter bar decides the same question by hand with `terminal.reader().peek(20) >= 0` (479, and 505 inside the sequence). A sequence whose bytes arrive more than 20 ms apart is read as `Esc`: the filter is cancelled (`handler.filter("")`), and the rest of the sequence goes to the level as keys (CC-044).
- Expected: one timing for one ambiguity.
- Why: `doc/design/terminal-client/15-overview.adoc:211-212` "`Esc` cancels it" means the key `Esc`, not an arrow key; the constant's own Javadoc (54) names the wait for "the rest of a terminal sequence".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g08-tui-7
- Cluster: C7

### CC-140 · minor · The header draws a breadcrumb that fits without removing control sequences
- Area: 11 full-screen views (one way of drawing)
- Where: the header line of every level
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java:425-431`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java:345-350`
- What the code does: `fitBreadcrumb` returns `text(rawPlace)` unchanged when it fits (`if (displayWidth(place) <= room) { return place; }`), and `header` appends it; `sanitizeCell` is reached only when the breadcrumb is cut (`fitLine`). Every other line of the layout goes through `padLine`, `fitRuns` or `roleLine`, which sanitize. The breadcrumb builders read (`PlanViewLevel.breadcrumb`, `WorkerActivityLevel.breadcrumb`, `ChangesLevel.breadcrumb`, `SystemLevel.breadcrumb`) clean their parts themselves; the titles of the project, ended-work and epic levels were not followed.
- Expected: the layout removes control sequences from every text it draws, the header included.
- Why: the class's own contract, `TuiLayout.java:33-34` "Every text that comes from the runtime passes through {@link OutputSafety} before it is drawn"; `doc/design/terminal-client/16-plan-view.adoc:142`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g08-tui-8
- Cluster: C7

### CC-141 · minor · A failed `/bin/kill` marks the loop thread interrupted and is otherwise silent
- Area: 12 Java rules
- Where: `Ctrl+Z` on a system without `/bin/kill`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:830-837`
- What the code does: `catch (IOException | InterruptedException _) { Thread.currentThread().interrupt(); }`. For the `IOException` of a missing binary nothing was interrupted, yet the thread's interrupt flag is set; the view has already left and re-entered the alternate screen, and the next timed read of the loop runs on an interrupted thread (JLine 4.7.1 `library/jline-4.7.1/src/BindingReader.java:239-240`: an interrupted read is thrown as `IOError`).
- Expected: the interrupt flag is set for an interruption only, and a suspend that could not happen is told.
- Why: java-core Review Rules: "A `catch` block that is empty, or logs and continues with a `null` or default value, so the caller receives that value as if the operation had succeeded."
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g08-tui-9
- Cluster: C7

### CC-142 · minor · `run()` checks only the size; the caller that passes a refused verdict would enter the alternate screen
- Area: 10 JLine
- Where: `OverviewFullScreenApp.run` when `canOpenFullScreen` is false for another reason than the size (no call found that reaches it: the verbs check `availability` first, `PlansCommand.java:137`, `PlanCommand.java:427`, `ProjectsCommand.java:161`, `SystemCommand.java:224`)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:311-323`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:377-381`
- What the code does: `run()` refuses below the overview's width and below `MIN_ROWS` and otherwise enters raw mode and the alternate screen; it does not ask `availability`. The app's branch `if (!TuiScreenDriver.canOpenFullScreen(...)) { ... return driver.run(this::buildScreen, _ -> false); }` relies on `run()` refusing, which holds for the two size reasons only; with `console.full_screen=false` or `TERM=dumb` on a large terminal it would draw. The refusal line of this path goes to `terminal.writer()`, not to stderr.
- Expected: the one verdict of `availability` decides in `run()` too.
- Why: `doc/design/terminal-client/15-overview.adoc:554` "The same verdict decides the greeting's hint, the console hand-off, and the refusal"; `:582-583` (the reason line goes to stderr).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g08-tui-10
- Cluster: C7

### CC-143 · minor · The header's longest wait is never computed or handed to the frame
- Area: 11 full-screen views / design against the code
- Where: `pm plans`, every level, while something needs the operator
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1194-1214`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1237-1255`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreen.java:32-34`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java:398-415`
- What the code does: `overviewHeaderCounts` returns three integers; `TuiScreen` has `needsCount`, `runsCount`,
  `pausedCount` and no member for a duration; `appendCount` draws `glyph + count`. The `since` of the items is not read
  for the header anywhere in the app.
- Expected: beside the needs count the header names the longest of these waits.
- Why: `doc/design/terminal-client/15-overview.adoc:43`: "`!1 2 h 32 min  ▶2  ‖1`: what needs the operator with the
  longest of these waits (from the `since` of the items)"; every header sample of 15, 16, 17, 24 and 25 shows it.
- Reach: `pm plans` with one open decision.
- Note: the frame's part (`TuiScreen`, `TuiLayout`) belongs to the `tui` reader; the app's part is that it supplies no
  such value.
- Status: new
- Old id: none (baseline=none)
- Second look: lowered from major: the facts hold: `TuiScreen.java:39-42` carries three counts and no wait, `overviewHeaderCounts` computes none (`OverviewFullScreenApp.java:1237-1255`), and `TuiLayout.java:398-415` draws glyph and count only, against `15-overview.adoc:43`. The count itself is right and every row of what waits shows its own age (`ProjectsOverviewLevel.java:785`, `:827`, `OverviewFormatting.java:756`), so nobody is misled and no task needs a detour: an element of the header that is missing, not a defect.
- Reader: g09-overview-app-4
- Cluster: C7

### CC-144 · minor · `systemBanner` and `systemBannerFromEvent` are written by three threads without a guard
- Area: 12 Java rules (shared mutable state)
- Where: `pm system` (or `S`) while the runtime drains: a `runtime.draining` event beside a `system.metrics` event,   a reconnect, or the key `r`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:320-321`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1915-1923`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:2660-2673`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:2576-2580`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1208`
- What the code does: both are plain fields (`private @Nullable String systemBanner; private boolean
  systemBannerFromEvent;`). `applyDrainingBanner` writes them on the thread `pm-overview-sse` outside the monitor;
  `refreshSystem` reads `systemBannerFromEvent` and then writes both, outside the monitor, on `pm-overview-sse`
  (`system.metrics`), on `pm-overview-recovery` (`readAgainAfterLoss` → `refreshActiveLevels`) and on the key thread
  (`r`, `w`, `b`, `p`); `openSystem` writes them under the monitor; `buildScreen` and `PAGE_UP`/`PAGE_DOWN` (`:2995`,
  `:3003`) read `systemBanner` under the monitor. The check `!systemBannerFromEvent || status.state() != DRAINING`
  followed by two writes is a check-then-act over two fields; an event's line can be replaced by a status line read
  before it, and the drawing thread has no happens-before edge to the writers.
- Expected: the pair is replaced as one value under one guard, as the class does for `refusals`.
- Why: the class's own rule at `:315-319` ("the refresh thread writes them and the render thread reads them, so they live
  in one immutable holder that is replaced as a whole"); `pm-dev-java:java-core` review rule "A check-then-act on shared
  state … with no lock and no atomic method"; `standards/java-concurrency.md` "Guiding Principle: Avoid Shared Mutable
  State".
- Reach: `pm system`, then `pm runtime stop` from a second terminal while work runs.
- Status: new
- Old id: none (baseline=none)
- Second look: lowered from major: the facts hold: `systemBanner` and `systemBannerFromEvent` are plain fields (`OverviewFullScreenApp.java:320-321`) written without a lock by the event thread (`:1915-1923` through `:1854`) and by `refreshSystem` (`:2660-2673`, outside its `synchronized` block at `:2683`; called from the event thread `:1858`, the reload `:2006` and the key `r` `:2974`), under the lock only in `openSystem` (`:2576-2580`), and read in `buildScreen` (`:1208`). The worst interleaving replaces the drain line that names what is left by the status's drain line, or shows a line one refresh too long; the next `system.metrics` event or `r` corrects it, and both lines state the same fact. The rule at `:315-319` speaks of `refusals` only, and `CLAUDE.md` has no rule on this.
- Reader: g09-overview-app-5
- Cluster: C7

### CC-145 · minor · A parse failure on a reading thread ends the thread, and the header keeps saying connected
- Area: 12 Java rules / 10 the event stream thread and its end
- Where: a `project.*`/`task.*` event while a project or ended-work level is shown, when the answer does not parse
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:2031-2038`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1701-1726`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1674-1683`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:890-894`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:902-914`, `pm-operator/src/main/java/de/planmarshall/operator/overview/SnapshotRecovery.java:98-110`, `pm-api/src/main/java/de/planmarshall/api/overview/ChangeSize.java:37-41`
- What the code does: `refreshActiveLevels` catches `IOException` only around `ProjectDetailResponse.fromJson` and
  `EndedWorkPage.fromJson`; the siblings `fetchNeedsOperator`, `fetchProjects`, `readPlan`, `refreshPlan` also catch
  `IllegalArgumentException`, which the records throw (`ChangeSize`: "A size of change is never negative").
  `connectAndStreamEvents` catches `IOException` only, the thread's `Runnable` nothing: an `IllegalArgumentException`
  ends `pm-overview-sse` with `connected` still `true`, so no later event is read and nothing says so.
  `SnapshotRecovery.run` calls `reading.getAsBoolean()` without a guard: the same exception ends the recovery thread, and
  `lost()` then stays as it was for the rest of the view.
- Expected: a reading thread survives an answer it cannot parse, or the view shows that it lost the stream.
- Why: `pm-dev-java:java-core` review rule on a `catch` that lets the caller go on "as if the operation had succeeded";
  `doc/design/terminal-client/15-overview.adoc:600-602` (the header says when the stream is not open).
- Reach: needs a runtime answer that violates a record's invariant; no call against the mock produces it, hence minor.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g09-overview-app-8
- Cluster: C7

### CC-146 · minor · `applyRefreshedData` reads the view stack from the stream and recovery threads outside the monitor
- Area: 12 Java rules (shared mutable state)
- Where: any structural event while the overview, a project or ended work is shown
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:2063-2070`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:256`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiViewStack.java`
- What the code does: `var currentLvl = stack.level();` runs on `pm-overview-sse` or `pm-overview-recovery` without
  `synchronized (this)`, while the key thread pushes and pops under the monitor. Every other access of `stack` from these
  threads is inside the monitor (`:1989-1993`, `:2091`, `:2110`, `:2124`), and the three `applyRefreshed…` methods check
  the level again under it, so the unguarded read only decides whether they are called.
- Expected: the stack is read under the monitor that guards it everywhere else.
- Why: `standards/java-concurrency.md` "Avoid Shared Mutable State" (confinement or one lock); the class's own pattern.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g09-overview-app-9
- Cluster: C7

### CC-147 · minor · The notice buffer stays active while a dialogue of the view runs
- Area: 10 JLine (the hand-off to a dialogue) / design against the code
- Where: `pm plans` → `Enter` on a need (or any menu act) → an event arrives while the dialogue is open
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:389`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:410`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1320-1340`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1889-1902`
- What the code does: `noticeBuffer.activate()` is called once in `run` and `deactivate()` once in its `finally`.
  `runDialogue` hands the task to `driver.suspendFor` and touches the buffer nowhere, so `holdNotice` keeps counting into
  the buffer during the dialogue and the notice appears only in the meanwhile line after `q`.
- Expected: as the design says, or the design is changed to what the code does.
- Why: `doc/design/terminal-client/15-overview.adoc:633-634`: "A notice that arrives while the dialogue runs is printed
  by the dialogue's own notice handling, not held by the view; the view's notice buffer is inactive while it is
  suspended."
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g09-overview-app-10
- Cluster: C7

### CC-148 · minor · The runtime menu's mnemonics are literals in the code, not texts of the catalogue
- Area: 11 (a key handled outside the registry) / 6 texts
- Where: `pm system`, `a`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:2498-2508`, `pm-api/src/main/resources/messages/system.de.properties:57-61`
- What the code does: `TuiMenuEntry.enabled("s", ACTION_STOP, …)`, `"r"`, `"u"`, `"c"` are written by hand; the labels
  come from the catalogue. In German the entry `r` is `Starte neu…` and `c` is `Suche nach einer neueren Version`.
  The plan, epic and hold menus take their mnemonics from `operator.actions.key.*` (`ActionMenus.key`).
- Expected: one source of a menu's mnemonics, the catalogue, in the language of the client.
- Why: `doc/design/terminal-client/19-actions.adoc:91`: "Its mnemonics are texts of the catalogue,
  `operator.actions.key.*` … in the language of the client"; `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiMenuEntry.java:18` ("already taken from the
  message catalogue").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g09-overview-app-11
- Cluster: C2

### CC-149 · minor · `E` on an overview row that names no project opens the first project's ended work
- Area: 11 full-screen views
- Where: `pm plans` below 120 columns, a folded group row (or an `N more` row, or the empty row) selected, `E`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:4336-4352`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:4373-4386`
- What the code does: `overviewScopeProjectId` resolves a need, an ended row and a plan row to their project and
  otherwise calls `fallbackProject`, which returns `cached.projects().getFirst().projectId()` for any other row id.
  The Javadoc above says "a machine item that belongs to none opens nothing"; a group row does open something.
- Expected: `E` opens the ended work of the row's project, and nothing (with a reason) where the row has none.
- Why: `doc/design/terminal-client/15-overview.adoc:202-203`: "`E` | the ended work of the selected project, or of the
  project shown".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g09-overview-app-12
- Cluster: C7

### CC-150 · minor · The completion level's footer offers `Enter open`, and `Enter` does nothing there
- Area: 11 (footer read from the registry)
- Where: `plans` → an ended plan → `c`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3383-3385`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:489-500`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java:806-809`
- What the code does: `openSelected` answers `true` for `PLAN_COMPLETION` without an act. `levelFooter` returns `null`
  for that kind, so the frame draws the registry's cells, `Enter open` among them. For the activity level the app does
  leave the cell out where it does not apply (`activityFooter`, `:514-519`).
- Expected: a level's footer names only keys that act on it.
- Why: `doc/design/terminal-client/15-overview.adoc:308-309`: "the footer can never advertise a key the level does not
  bind"; `:390` "A key the registry does not bind on a level is not drawn in that level's footer".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g09-overview-app-13
- Cluster: C7

### CC-151 · minor · The system level follows `Work` and `p` differently from the design
- Area: design against the code
- Where: `pm system`, `Enter` on `Work`; `p`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:4607-4625`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:4643-4668`
- What the code does: `followWorkToOverview` always opens the band `BAND_RUNS`, whatever state the figure names. `p`
  switches to one project: `initialSelection.project()` or `cached.projects().getFirst()`; from the `projects` root
  `cachedProjects` is empty, so `p` only says `operator.system.per_project_unavailable`.
- Expected: as the design says, or the design names the one-project form.
- Why: `doc/design/terminal-client/25-system.adoc:132` ("plans in a state as the overview filtered to it");
  `doc/design/shared/system.adoc:90` ("_Per project_ shows the same lines once per project with running work").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g09-overview-app-14
- Cluster: C7

### CC-152 · minor · Logic that exists twice (the class and a level, or two places of the class)
- Area: 3 what is repeated / 11 one place for a width
- Where: no call; maintenance
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1244-1251`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:508-511`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:544`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1146-1152`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1801-1807`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:3587-3596`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:3647-3656`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:3717-3724`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:3776-3783`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:3839-3847`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:4238-4246`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:3770-3775`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:3830-3837`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:2231-2234`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:3948-3949`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:5112-5113`, `pm-operator/src/main/java/de/planmarshall/operator/Answers.java:31-33`, `pm-operator/src/main/java/de/planmarshall/operator/Answers.java:3479`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:434`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:527`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:694`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:1304-1318`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:282`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:4801-5101`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:2702-2733`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:4429-4492`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:4627-4682`
- Expected: one place per rule.
- Why: brief area 3 and 11 ("the width of a character computed in one place" extends to the one threshold table,
  `15-overview.adoc:493-516`).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g09-overview-app-15
- Cluster: C9

### CC-153 · minor · `redrawSoon` raises `WINCH` into whatever handler is installed
- Area: 10 JLine (signals)
- Where: an event or a finished read while a dialogue of the view owns the terminal
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:1690-1699`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:327-330`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:363`
- What the code does: `terminal.raise(Terminal.Signal.WINCH)` is the app's "draw again". The driver's handler is empty
  ("the loop resizes and redraws on its next turn") and the loop wakes by `peek(POLL_MILLIS)` every 250 ms, so the raise
  draws nothing sooner. While a dialogue runs, `running` is still `true` and the handler installed is the
  `LineReader`'s (`LineReaderImpl.java:704`, `terminal.handle(Signal.WINCH, this::handleSignal)`), which gets a resize
  it did not have.
- Expected: the model is marked changed for the loop; no signal is sent to a reader that did not resize.
- Why: `doc/design/terminal-client/15-overview.adoc:668`: "the events of the runtime only update the model and mark it
  changed, and the view's loop redraws, waiting for a key with a short timeout"; JLine 4.7.1 `src/Terminal.java:375-387`
  (`raise` calls the registered handler).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g09-overview-app-16
- Cluster: C7

### CC-154 · minor · A held plan is drawn with the sign of a paused one
- Area: 11 one way of drawing (the same state mapped twice, differently)
- Where: `plans`, a project's level by plan or by epic, a plan whose `phase_state` is `held`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:76-86`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java:229-230`, `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java:212-222`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:86`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:325-330`
- What the code does: `PHASE_GLYPHS` ends with `Map.entry(HELD, Glyphs.PAUSED)`, and `ProjectWorkLevel.formatPlanRow`
  builds the state cell from `OverviewFormatting.stateGlyph(plan.phaseState()) + " " + shortPhaseState(...)`, so a held
  plan reads `‖ held`. The epic view maps the same state the other way: `case HELD, WAITING -> "!"`.
- Expected: a held plan carries `!` on every level.
- Why: `doc/design/terminal-client/15-overview.adoc:48` "`‖` (`Glyphs.PAUSED`, U+2016) is the single-cell glyph of the
  paused and the pausing state in every layout … A held plan carries `!`, because it waits for the operator."
- Reach: `pm-operator plans`, `Enter` on a project that has a held plan.
- Status: new
- Old id: none (baseline=none)
- Second look: lowered from major: `OverviewFormatting.java:86` maps `held` to `Glyphs.PAUSED` and `ProjectWorkLevel.java:229-230` draws it, against `15-overview.adoc:48`; but the same cell prints the word "held" beside the sign, in the attention role (`OverviewFormatting.java:314`, `:349`), and the need cell names the hold, so nobody reads the plan as paused: only the sign deviates. `EpicViewFormatting.java:212-222` is not a place of the defect: it already draws `!` for `held`.
- Reader: g10-levels-3
- Cluster: C8

### CC-155 · minor · The head of an ended plan prints the wire word of its outcome
- Area: 6 texts from the catalogue
- Where: `plans`, `E`, `Enter` on an ended plan (and `plan <plan_id>` of an ended plan read from the ended pages)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java:595-605`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3770-3775`, `pm-api/src/main/resources/messages/plan_view.en.properties:207`
- What the code does: the app passes `item.outcome()` as it came (`new EndedInfo(outcome, item.reason(), …)`), and
  `summaryRow` adds `PlanViewFormatting.clean(ended.outcome())` and joins outcome, time and reason with the dot
  separator by hand. A plan ended as `no_change` or `handed_back` shows exactly that token, in both languages. The key
  the design gives for this line, `operator.plan.header.ended` (`{outcome} {when} · {reason}`), is in the packs and no
  main class reads it; the ended-work row one level up shows the same value as its catalogue word
  (`EndedWorkLevel.java:189-199`).
- Expected: the head names the outcome with the word of the catalogue, in the form of `operator.plan.header.ended`.
- Why: `doc/design/terminal-client/16-plan-view.adoc:211` "the header names its outcome (How a Plan Ends), when it
  ended, and its reason (`Cancelled  Tue 15:44 · the approach is replaced by plan relay-v2`)";
  `doc/design/terminal-client/16-plan-view.adoc:293-295` lists the key. Ledger ids 007 and 009 replace the head as a
  whole; the wire word is not named there.
- Reach: `pm-operator plans`, `E`, `Enter` on a plan that ended as `no_change`.
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/located/cli-3-plan-overview-reports.md:28` 009 and `:26` 007 (the head of an ended plan is replaced; staged as CR2-009 in `plans/PLAN-UI3-16-overview-and-plan-page.md:82`; the wire word is not named)
- Second look: lowered from major: `openEndedPlanById` (`OverviewFullScreenApp.java:3770-3775`) passes `item.outcome()` as served and `summaryRow` (`PlanViewLevel.java:595-605`) prints it through `clean` only; `operator.plan.header.ended` (`plan_view.en.properties:207`) has no caller in `pm-operator`, so the head reads `no_change` or `handed_back`, in German too. The outcome shown is the true one and nobody is led to a wrong act: a wire word in place of the catalogue's word, which the ledger rates minor elsewhere (CR2-089, CR2-090).
- Reader: g10-levels-5
- Cluster: C8

### CC-156 · minor · Width, truncation, wrapping and padding computed beside `TuiLayout`
- Area: 11 the width of a character computed in one place
- Where: `status`, `needs` (printed need rows); `plan <id>` → `Enter` on a task → `Enter` on an entry; `plan report`;   `system`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:866-890`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:961-962`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:978-992`, `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java:395-427`, `pm-operator/src/main/java/de/planmarshall/operator/planview/ActivityLines.java:112`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java:38-39`, `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java:404-410`, `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java:538`
- What the code does: `OverviewFormatting` calls `WCWidth.wcwidth` itself in three loops (`truncatePrinted`,
  `fitPrintedLine`, `visibleWidth`) and has a truncation of its own beside `TuiLayout.truncate` (`TuiLayout.java:220`);
  `WorkerActivityLevel.wrap`/`widthEnd` is a second word wrap beside the private one of `TuiLayout.java:592`;
  `PlanCompletionLevel` (`"%-16s"`, `"%-19s"`) and `SystemView.workerLine` (`"%-14s%-10s%-12s"`,
  `" ".repeat(Math.max(0, 12 - state.length()))`) and `modelLine` (`"%-22s %s"`) pad by `char` count through
  `String.format`, not by display width (`TuiLayout.pad`, `TuiLayout.java:306`). `PlanCompletionLevel.entry` joins the
  padded label and the value with no separator, so a label of 16 characters or more runs into its value.
- Expected: a cell's width, its cut and its padding come from the one place of the `tui` package.
- Why: `doc/design/terminal-client/15-overview.adoc:518-520` "Every cell is truncated to the terminal's column width
  without splitting a surrogate pair or a wide glyph … A cell's display width is its number of columns, not its number
  of `char`s"; brief area 11.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-6
- Cluster: C8

### CC-157 · minor · The folded need group row is laid out by hand, with a width that depends on the language
- Area: 11 a width and a padding computed in a level
- Where: `plans` below 120 columns, band _Needs you_
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:819-849`
- What the code does: `groupRow` builds one plain string: `String.format("%3d ", number)`,
  `var labelWidth = "de".equalsIgnoreCase(locale.substring(0, Math.min(2, locale.length()))) ? 14 : 12;`,
  `String.format("%2d ", count)`, `String.format("%6s", TuiLayout.truncate(age, 6))`, and pads the text with
  `" ".repeat(...)`; `target` is `columns - 3`. It is the only work row of the overview that is no `RowLayout`, and the
  `String.format` calls take the JVM's default locale. (The age cut to six cells is ledger id 070, the missing role id
  100; this finding is the hand-built row and the language test.)
- Expected: the group row is laid out by the shared row layout, its label column as wide as its texts.
- Why: `doc/design/terminal-client/15-overview.adoc:111-115` "a row's first line is an ordered list of segments … and
  the layout draws it"; `doc/design/terminal-client/15-overview.adoc:75` one column grid for every row of the overview.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-7
- Cluster: C8

### CC-158 · minor · One state is turned into a sign, a role and a word in parallel switches that already differ
- Area: 11 the same formatting implemented twice
- Where: every level that shows a state: the project level, the epic view, the plan view, the activity head
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:282-295`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:343-354`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java:87-100`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java:123-137`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java:735-746`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java:887-899`, `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java:698-706`
- What the code does: the plan's phase state has two word tables: `OverviewFormatting.formatPhaseState` (keys
  `overview.state.*`, the switch on the value as it came) and `PlanViewFormatting.phaseState` (keys
  `plan.node.state.*` for `done/running/waiting/failed/planned`, `overview.state.*` for the rest, lower-cased first),
  so `waiting_for_you` reads `overview.state.waiting_for_you` in one view and `plan.node.state.waiting` in the other.
  A task's status is switched three times with three lists: `taskRole` knows `success` and `failure`,
  `shortTaskState` knows `planned` and `waits_slot`, `taskGlyph` neither. The role of a state is decided in
  `OverviewFormatting.stateRole`, `EpicViewLevel.roleOfStatus`, `PlanViewLevel.roleOf` and `OperatorStyle.stateRole`.
  CC-154 is what such a pair produced.
- Expected: one table per closed list gives the sign, the role and the word of a state.
- Why: brief area 11 "the same formatting … implemented twice in two packages"; `doc/design/shared/plan-overview.adoc:105`
  one closed list of states for both clients.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-8
- Cluster: C8

### CC-159 · minor · Five `clean` methods with five results
- Area: 11 the same formatting implemented twice
- Where: every level
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:109-111`, `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java:61-66`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java:69-71`, `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportsLevel.java:261-263`, `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java:731-733`
- What the code does: the overview strips control sequences, replaces `\n` and `\t` and trims; the epic view does the
  same without trimming; the plan view goes through `TuiLayout.sanitizeCell` and `strip()`; the reports and the system
  view strip control sequences only and keep line breaks. The drawing layer sanitizes every run again
  (`TuiLayout.java:908`, `RowLayout.java:1231`), so on screen the difference is the trimming; in the printed forms that
  reuse these methods it is the line break.
- Expected: one cleaning of a runtime text for a cell, in one place.
- Why: brief area 11; `doc/design/terminal-client/16-plan-view.adoc:142` "Every text, tool target, path, destination and id is printed
  after the control sequences are removed" (one rule, so one place).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-9
- Cluster: C8

### CC-160 · minor · The pull request number, the unmeasured tasks, a need's scope and a worker's row are each formatted twice
- Area: 11 the same formatting implemented twice; 6 a literal beside the catalogue's text
- Where: the project level, ended work, the epic view, the completion level; the plan view's tokens; `needs`; `system`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java:306-307`, `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java:172`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:601-603`, `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java:228-230`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java:101-103`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java:655-659`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java:255-258`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:1053-1064`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:802-813`, `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java:197-211`, `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java:400-412`
- What the code does: the number of a pull request comes from the catalogue in two levels (`overview.plan.pull_request`,
  `plan.view.pull_request`, both `#{number}`) and from the literal `"#" + number` in four. The count of tasks not
  measured is the text `operator.plan.tokens.coverage` in the plan view and `unmeasured + " / " + usage.tasksTotal()`
  in the completion level. `printedScope` and `NeedsBand.scopeOf` are the same four branches. A worker is a
  `RowLayout` in the section _Workers_ (`workerLayout`) and a `String.format` line of other widths in the details of
  the root figure and in the printed view (`workerLine`).
- Expected: each of these is formatted in one place, and that place reads the catalogue.
- Why: brief areas 6 and 11; `doc/design/terminal-client/25-system.adoc:121` the worker rows take the shared grid's
  label and sub-label columns.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-10
- Cluster: C8

### CC-161 · minor · Texts and signs written as literals in a level
- Area: 6 texts from the catalogue
- Where: `epic <epic_id>` (head row); the reports level and `reports` (the subject's role); the project level
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java:661-662`, `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportRoles.java:101-110`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java:147`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:82-83`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:382`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java:334`, `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java:219`
- What the code does: the epic's head row is `marked(...) + Glyphs.SEP + "epic   "`: the word `epic` is a literal
  where `common.kind.epic` (`epic` / `Epic`) exists and is used two packages away. `ReportRoles.endedTail` searches the
  subject for the literals `"ended:"` and `"beendet:"`, words that belong to the catalogue's subject texts. The sign of
  what waits is the literal `"!"` or `"! "` in four places while `Glyphs.NEEDS` is the constant the band heading uses
  (`ProjectsOverviewLevel.java:307`); only a `Glyphs` constant goes through the ASCII table by name.
- Expected: a word shown to the operator comes from the catalogue, a sign from `Glyphs`.
- Why: brief area 6; `CLAUDE.md` Code Standards (the catalogue text is the contract); the German head of an epic reads
  `epic` where every other row reads `Epic`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-11
- Cluster: C2

### CC-162 · minor · A value outside a closed list is printed as the wire sent it
- Area: 6 texts from the catalogue
- Where: a project's plan row, the plan view's head, a pruned node, `system` (work by state), an own call of the   completion level, each with a value the client does not know
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:293`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:317`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java:124-135`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java:828-830`, `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java:351-356`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java:203`
- What the code does: the default branches return the token (`default -> clean(phaseState)`), with `_` replaced by a
  space in two of them (`pruneReason().replace('_', ' ')`, `state.replace('_', ' ')`). In `PlanViewFormatting.phaseState`
  the local is named `clean` but is the raw value (`var clean = state != null ? state : RUNNING; … default -> clean;`),
  the one place of the package that returns a runtime text without `PlanViewFormatting.clean`; the drawing layer
  sanitizes it again, a printed caller does not. The same files have the other answer too: `shortTaskState` and
  `closedWord` return `plan.node.state.short.unknown` / `common.unknown`, `formatNeedsItemKind` returns `state.unknown`.
- Expected: one answer for a value outside a closed list, and it is a word of the catalogue.
- Why: `doc/design/terminal-client/16-plan-view.adoc:233` "no word of the wire is printed: a state, a reason and a cause
  are the words of the catalogue" (said for the printed plan; the levels share these methods).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-12
- Cluster: C8

### CC-163 · minor · The language is decided by a string test in three places
- Area: 11 the same formatting implemented twice; 6
- Where: byte figures of `system` and of the activity; the folded need group row; the role of an ended report
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemFormatting.java:40-42`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:823`, `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportRoles.java:34-35`, `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportRoles.java:80-88`
- What the code does: `locale.toLowerCase(Locale.ROOT).startsWith("de") ? Locale.GERMAN : Locale.ROOT` picks the decimal
  mark; `"de".equalsIgnoreCase(locale.substring(0, …))` picks a column width; `LANGUAGES = List.of("en", "de")` is the
  list of packs `outcomeRole` renders `overview.ended.outcome` in, to find the outcome a subject text names by
  comparing texts. A third pack, or a changed outcome text, changes none of the three.
- Expected: the catalogue (or the display layer of `pm-api`) answers what depends on the language; a role is decided
  from a served value, not from a rendered text.
- Why: brief area 11; `doc/design/terminal-client/24-reports.adoc:53` "the role the outcome names paints the whole
  subject cell" (the outcome, not its rendering); `doc/design/terminal-client/25-system.adoc:79` the number format is
  the one of Texts and Languages.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-13
- Cluster: C8

### CC-164 · minor · The explorer's menu writes its keys by hand beside the registry
- Area: 11 every key in one registry
- Where: `projects`, `Enter` on a project (the actions in place) and the direct keys `e p r u c x n E *`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerActions.java:81-99`, `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerActions.java:107-113`, `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerActions.java:129-135`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java:948-960`
- What the code does: the menu entries carry their trigger as a literal (`entry("c", CONTINUE_SETUP, …)`,
  `TuiMenuEntry.disabled("e", ADD_EPIC, …)`, `entry("E", ENDED_WORK, …)`), and `TuiKeyRegistry.projectsNavigation` binds
  the same nine keys to `TuiKeyAction`s (`new Binding("e", TuiKeyAction.ADD_EPIC)` …). The letter the menu shows and the
  key the level binds are two lists that nothing in these classes ties together.
- Expected: the menu takes the key of an action from the registry.
- Why: `doc/design/terminal-client/15-overview.adoc:308-311` "Every level declares its bindings in one registry
  (`TuiKeyRegistry`); the footer is generated from it, so the footer can never advertise a key the level does not bind";
  `doc/design/terminal-client/17-projects.adoc:89-93` the menu's letters are the direct keys.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-14
- Cluster: C8

### CC-165 · minor · The epic view reads a landing's analysis out of the text of an event
- Area: correctness of what a level computes itself
- Where: `epic <epic_id>`, `Enter` on _Landings_, `?` on a landing
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java:578-598`, `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java:545-561`
- What the code does: `analysisFor` walks the events, looks for the literal `"analysis:"` in the event's text and takes
  the rest when the text starts with the plan id (`startsWithPlanId`). The list of landings itself is every work row
  that has a pull request number, and its count is `Math.max(epic.landings(), landings.size())`. An event text in
  another language, or one that names the plan by its title, yields no analysis; a plan with an open pull request counts
  as a landing.
- Expected: the level shows what the epic resource serves as landings and their analysis, or nothing.
- Why: the class's own contract (`EpicViewLevel.java:47-48` "The model is pure: it turns the epic resource into rows");
  brief: a count or a derivation computed in the client that the runtime serves.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-15
- Cluster: C8

### CC-166 · minor · The tokens by phase overwrite each other under one title, and every part carries the total's floor
- Area: correctness of what a level computes itself
- Where: `plan <plan_id>`, `t`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java:628-641`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java:642-653`
- What the code does: the sum per top-level node goes into a map by its title with `byPhase.put(nodeTitle(node, locale), tokens)`,
  so two nodes of one title keep the last sum only, and their row ids (`"tokens:phase:" + title`) would be equal; the
  sums by role use `merge`. Every part is formatted with `tree.tokensSoFar().floor()`, the floor of the plan's total, so
  a phase or a role whose tasks were all measured still reads `≥`. A role of `0` tokens is listed, a phase of `0` is not.
- Expected: the parts add up to the total, and a part is a floor only when one of its own tasks was not measured.
- Why: `doc/design/terminal-client/16-plan-view.adoc:61` "the total with its split, a floor with `≥` and the count of
  tasks not measured where there are any … `t` shows below the header the same figure by phase and by role". Ledger id
  057 names the opposite fault of the printed form (`floor=false` for the parts); the two forms differ.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-16
- Cluster: C8

### CC-167 · minor · `ChangesLevel` guards one of its five fields and reads that one three times in a call
- Area: 12 Java rules (shared state)
- Where: `plan <plan_id>`, `d`, while a capture lands
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/planview/ChangesLevel.java:75-84`, `pm-operator/src/main/java/de/planmarshall/operator/planview/ChangesLevel.java:128-145`, `pm-operator/src/main/java/de/planmarshall/operator/planview/ChangesLevel.java:201-224`
- What the code does: the comment says a capture replaces the list "on the live refresh's thread" and makes `answer`
  an `AtomicReference`; `size`, `openPath`, `openFile` and `openRow` are plain fields the same `update` writes. `rows`
  reads `answer.get()` in `stateRows` twice and then casts a third read (`(PlanChangesCaptured) answer.get()`), and
  tests `openFile != null` before it passes the field on. Every caller I read holds the monitor of
  `OverviewFullScreenApp` around `update`, `showFile`, `closeFile` and the refreshing `rows`
  (`OverviewFullScreenApp.java:2437-2440`, `:2444-2450`, `:4046-4051`, `:4078-4083`); the class neither says so nor is
  it safe without it.
- Expected: the class states the lock its callers must hold, or reads its state once per call.
- Why: skill `pm-dev-java:java-core`, Review Rules: "A check-then-act on shared state … with no lock and no atomic
  method". No call that breaks it was found: minor.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-18
- Cluster: C8

### CC-168 · minor · Help texts of 64 commands, 245 options and 69 parameters exist only as English literals in the annotations
- Area: 6 Help and usage texts
- Where: `pm-operator web --help`, `pm-operator config --help`, `pm-operator plan pause --help`, … with the interface language `de`; the same texts are the candidate descriptions of the console's completion
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:338`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:561-566`, `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java:120`, `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java:37`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:60`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:218-225`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java:355-361`, `pm-api/src/main/resources/messages/operator.en.properties:1044-1148`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:682`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:754`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:856`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:912`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:944`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:976`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:1008`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:1031`, `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java:50`, `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java:99`, `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java:161`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:218`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:439`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:504`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:545`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:727`, `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java:59`, `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java:178`, `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java:200`, `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java:222`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:984-1015`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1051-1064`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1755-1766`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1814-1829`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:92-100`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:692-720`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:863-871`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:1041-1045`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:101`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:225-233`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:446-455`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:552-566`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:734-741`, `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java:79-93`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectsCommand.java:60-64`, `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java:87-99`, `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:122-127`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1239`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:172-203`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:84-86`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:143`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:150-159`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:173`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:206`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:233`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:261`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:46-79`, `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java:66-75`, `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java:143`, `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java:150-155`, `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java:207-211`, `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java:55`, `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java:46-51`, `pm-operator/src/main/java/de/planmarshall/operator/RecipeCommand.java:52`, `pm-operator/src/main/java/de/planmarshall/operator/RecipeCommand.java:59-100`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:72-77`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:261`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:268-272`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:396`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:403`, `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java:48-55`
- What the code does: Descriptions come from two sources. 103 of 104 `@Command`, 255 of 258 `@Option` and 68 of 69 `@Parameters` carry a literal English `description = "…"`; `rootCommandLine` then sets the catalogue as picocli's resource bundle (`applyResourceBundle`), which overrides a literal only where a key exists. The catalogue holds `pm-operator.<path>.usage.description` for 40 of the 104 commands (in `en` and `de`), a text for 24 of the 269 option declarations a command line carries (mixins counted per use: the ten `operator.json.option.*`, nine `plan.option.*`, three `control.epic.next.option.*`, `pm-operator.option.tui`, `mixinStandardHelpOptions.help`) and for 2 of 71 positionals. Everything else (all sub-commands of `web`, `runtime`, `config` but `check`, `credentials`, `project`, `client`, `epic`, `roles`, `accept-edit`, `reports`, `recipe run`, `lesson check`, and the top-level `sweep`) prints the literal in every language.
- Expected: Every description a help page or a completion menu shows comes from the catalogue in the interface language.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:188` "`pm-operator` renders its texts from the message catalogue of `pm-api` in the interface language the runtime status names"; `doc/specification/cli-and-security/01-cli-and-installer.adoc:276` "the commands and options of a client are the same in every language; only the texts are translated"; picocli 4.7.7 resolves a description from the bundle by `descriptionKey`, then by the option names, and falls back to the annotation (`CommandLine-4.7.7.java:8950-8962`, `:10055-10059`; commands `:8196`).
- Reach: interface language `de`, `pm-operator web --help`: the list of the six sub-commands and every option line are English under the German headings `usage.commandListHeading`/`usage.optionListHeading`.
- Same pattern, found by another reader (g01-commands-a, Help texts: sub-verbs of `epic`, `project`, `client` and almost every option are English literals with no catalogue key): the bundle holds 42 keys below `pm-operator.` per language: the usage description of the   top-level verbs, of `plan` and its eleven sub-verbs, of `config check` and `lesson release`. No key exists for a   sub-verb of `epic`, `project` or `client`, and none for an option or a parameter except the ones that carry a   `descriptionKey` (`plan.option.*`, `operator.json.option.*`, `pm-operator.option.tui`, `control.epic.next.option.*`,   `operator.completion.usage.shell`). picocli then shows the annotation's English literal.
- Same pattern, found by another reader (g02-commands-b, Help texts of the sub-commands and of nearly every option are English literals in the annotations): every `description = "…"` of the eleven files is a literal (`@Command(name = "set", description = "Sets one configuration key at one level.")` :1239; `@Option(names = "--drain", description = "Stop gracefully after active work completes")` `RuntimeCommand.java:168`; `@Option(names = "--watch", description = "Watch status updates")` `StatusCommand.java:122`). The catalogue has `pm-operator.<verb>.usage.description` for the top-level verbs and one nested key, `pm-operator.config.check.usage.description` (`pm-api/src/main/resources/messages/operator.en.properties:1133`); it has no key for `config show|set|unset|<aspect>|consents|documents|cleanup`, `credentials *`, `roles *`, `runtime *`, `web *`, and no option key (a search for bare option-name keys finds none). Only three options carry a `descriptionKey` (`--json` of `config check` :1127, `status` `StatusCommand.java:104`, `system` `SystemCommand.java:82`). The German help of these verbs is therefore English below its headings.
- Same pattern, found by another reader (g03-commands-c, Option, parameter and sub-verb descriptions are literals with no catalogue key: the German help is half English): the bundle (`PmOperator.applyResourceBundle`, `MessageCatalogue.resourceBundle`) holds   `pm-operator.<verb>.usage.description` for the ten top verbs of this area except `sweep`, and for `lesson release`;   `operator.de.properties` holds the same ten. No key exists for `lesson check`, `recipe run`, `reports read`,   `reports open`, the five `accept-edit` forms or `sweep`, and none for any option or positional parameter except the   three that carry a `descriptionKey` (`--json` of needs/questions/reports, `--all` of needs). Everything else prints   its English annotation text in every language, e.g. `@Option(names = "--words", description = "Answer in operator's own words")`.
- Status: new
- Old id: none (baseline=none); ledger on `main` (read in the main checkout, not at the pin): `.plan/orchestrator/ui-improvements-3/located/cli-1-choices-decisions-words.md:105` 255; `.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-22-words-and-help-in-both-languages.md:18` CR2-255 (rated minor there)
- Second look: reproduced; main run set minor from major: its four second looks disagreed (three reproduced it as major, the one of reader g01's copy lowered it: the English help is right in content and misleads nobody, and the ledger rates the same point minor, CR2-255); the main run let the lower rating stand
- Reader: x1-picocli-tree-1, g01-commands-a-10, g02-commands-b-7, g03-commands-c-7
- Cluster: none

### CC-169 · minor · Three places build a `CommandLine`, and two of them differ from the root
- Area: 8 Scoped values and the factory
- Where: every `PmOperator.execute` (the probe); `ActionSupport.open` from the chat of a plan or an epic (the single-command line)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:293-295`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:333-341`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:386-398`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:410-425`
- What the code does: `rootCommandLine` (line 334) is the full construction: factory, writers, `--help` mixin on every sub-command, bundle, colour scheme; `execute` adds the two handlers and the execution strategy. The probe of `parsedHelp` (line 293) is `new CommandLine(new PmOperator(context), new Factory(context))` and nothing else: its sub-commands have no `--help`, so `status --help` is refused by the probe and answered only by the fallback token scan, and `--help` behind an option that takes a value is that option's value in the probe and an error in the real line. `commandLine(context, command, out, err)` (line 388) sets handlers, bundle and colours but no `--help` mixin and no execution strategy, and makes `plan`/`epic`/`answer`/`projects` a root, so `formatUnmatchedMessage` takes its `cmd.getParent() == null` branch (`PmOperator.java:481-486`) and would name the argument an unknown verb of `pm-operator`.
- Expected: One construction of the configured command line, used by every caller.
- Why: the method's own contract at `PmOperator.java:377-378` "the context, the resource bundle and the exception handling the operator's own command line uses"; `PmOperator.java:282-285` ("Reads the help request from picocli's own parse").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x1-picocli-tree-10
- Cluster: C1

### CC-170 · minor · `--json` and `--no-input` are read from the raw arguments beside the parser
- Area: 4 Conversion and validation
- Where: `pm-operator answer Q-1 --note --json` (the note is the text `--json`)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:255-269`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:194-197`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectSelector.java:175-177`
- What the code does: `machineReadable(args)` scans the tokens for `--json`/`--json=` and decides the glyph conversion of both streams and the form of every error before anything is parsed; `ProjectSelector.mayAsk` does the same with `List.of(args).contains("--no-input")`. A token that is the value of another option counts as the flag. The same class solved this for `--help` with a parse (`parsedHelp`, lines 282-299) and says why.
- Expected: Whether a run is machine-readable is what the parser matched.
- Why: `PmOperator.java:282-284` "Reads the help request from picocli's own parse, so an option's value is never read as one".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x1-picocli-tree-11
- Cluster: C1

### CC-171 · minor · Option groups are declared again in every command; two mixins cover 5 of about 130 repeated declarations
- Area: 3 What is repeated and should be shared
- Where: no call; the pattern behind CC-011 and -12
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:45-78`, `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java:168-177`, `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java:299-308`, `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java:374-383`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:984-1013`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:696-714`, `pm-operator/src/main/java/de/planmarshall/operator/RecipeCommand.java:63-99`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1070-1077`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1252-1263`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1309-1320`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:984-1015`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:696-716`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1010`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1063`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1281`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1828`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:711`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:773`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:1018`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:232`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:565`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:740`, `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java:92`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:559`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:737`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1825`, `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java:158`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:202-203`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:83-86`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:156-160`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:186-190`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:216-220`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:243-247`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:271-272`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:60-61`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:65`, `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java:70-75`, `pm-operator/src/main/java/de/planmarshall/operator/RecipeCommand.java:63`, `pm-operator/src/main/java/de/planmarshall/operator/RecipeCommand.java:77-97`, `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java:154`, `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java:210`, `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java:46`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:72`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:261-272`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:396-404`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1656`, `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java:134`
- What the code does: The module has five `@Mixin` uses of two classes (`CommonAddOptions` in `plan add` and `epic add`, `TerminationOptions` in `plan cancel`, `plan abandon`, `epic cancel`) and no `@ArgGroup`. Declared again and again, counted over the 258 `@Option`: `--project` 35 times with 11 texts (required in the four `accept-edit` forms, optional elsewhere); `--no-input` 32 times with 9 texts; `--yes` 17 times; `--plan` 9; `--json` 10 (each with its own key, which the design asks for); `--drain`/`--when-done`/`--now`/`--no-input` as one group three times in `runtime stop|restart|upgrade`; the sources `--document`/`--by-others`/`--issue`/`--copy`/`--move`/`--no-input`/`--entry` three times in `plan add`, `epic add`, `recipe run` (`recipe run` also declares `--project`, `--title` and `--description` itself instead of using `CommonAddOptions`); the level `--machine`/`--project`/`--plan` three times in `config show|set|unset`; `--project` with one text seven times in the `config` aspects and three times each in `epic decompose|review|instruct` and `roles list|show|qualify`; `--by`/`--by-epic`/`--ended` twice (`status`, `plans`); `--tokens`/`--components` twice; `--port` twice.
- Expected: A group the design names once (`<level>`, `<source>`, `common`, `01-commands.adoc:132-137`) is declared once.
- Why: `doc/design/terminal-client/01-commands.adoc:132-137`; picocli 4.7.7 manual "18.2. Mixins" at `picocli-manual-4.7.7.txt:9041-9046` ("A mixin is a separate class with options … that you want to reuse in one or more other commands").
- Same pattern, found by another reader (g01-commands-a, The same options are declared again per verb, with other names and descriptions): `--document`, `--by-others`, `--issue`, `--copy`, `--move`, `--no-input` and `--entry` stand in   both `AddCommand`s beside the shared `CommonAddOptions` mixin. `--no-input` carries four different descriptions   ("Stop on missing required input", "Non-interactive mode", "Ask nothing", "Stop instead of asking on a conflict").
- Same pattern, found by another reader (g02-commands-b, `--yes` has two spellings and `--no-input` five descriptions): `{"-y", "--yes"}` in `ConfigCommand.java:1414`, `:1713`, `:1959`, `ConfigCleanupCommand.java:104`, `CredentialsCommand.java:571`, `:619`, `:694`, `RolesCommand.java:311`, `WebCommand.java:134`, `:333`; `--yes` alone in `CleanupCommand.java:158` and `ConfigCommand.java:1656`, so `-y` is an unknown option on those two verbs. `--no-input` is described differently wherever it is declared ("Do not prompt if choices needed" `ConfigCommand.java:1411`, "Stop at a conflict instead of asking" `:1263`, `:1320`).
- Same pattern, found by another reader (g03-commands-c, `--no-input`, `--project`, `--yes` and the sources are redeclared per command with differing texts, and `--no-input` is missing where the design says it changes nothing): `--no-input` is declared nine times with three descriptions ("Non-interactive mode",   "Non-interactive mode: stop at the confirmation", "Stop on missing required input"); `--project` ten times with   three ("Target project ID", "Filter by project ID", "Project that owns the scope"), `required` in the four store   forms of `accept-edit` only. `reports read`, `reports open`, `lesson release`, `needs`, `questions` and `sweep` declare no `--no-input`,   so the option is an unknown option there (exit `2`). The `<source>` options of `recipe run` repeat those of   `plan add` and `epic add` field by field.
- Same pattern, found by another reader (x1-picocli-tree, `--yes` has the short form `-y` on 14 verbs and not on 3): 17 commands declare `--yes`, each with its own annotation and 16 different description texts; 14 declare `{"-y", "--yes"}`, the three above `--yes` only, so `-y` is an unknown option there.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x1-picocli-tree-13, g01-commands-a-15, g02-commands-b-13, g03-commands-c-11, x1-picocli-tree-12
- Cluster: C1

### CC-172 · minor · Exclusions are checked by hand in at least 14 places and end three different ways, one with a literal English sentence
- Area: 3 What is repeated and should be shared (5 Refusals and exit codes)
- Where: `pm-operator plan add --project p --copy --move --no-input` (exit 1, literal); `pm-operator plan cancel P-1 --close-pr --keep-pr` (exit 2, catalogue); `pm-operator runtime stop --now --drain` (exit 2, catalogue)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StartAnswers.java:75-77`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:126-135`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:233-234`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:812-813`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:1054-1058`, `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java:107-118`, `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java:195`, `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java:319`, `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java:556`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1527`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1612`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1672`, `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:2192-2195`, `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java:211-218`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1054-1061`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1113-1122`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1817-1823`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1850-1853`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:1004-1008`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:705-709`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:126-136`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:233-235`, `pm-operator/src/main/java/de/planmarshall/operator/RecipeCommand.java:90-94`, `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:156-159`, `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java:55-60`, `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java:75`, `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java:185`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:282-284`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:711-728`
- What the code does: No `@ArgGroup(exclusive = true)` exists. `ActionSupport.contradicts` (four uses) and `RuntimeCommand.rejectContradiction` (three) print a catalogue text and return 2; `ConfigCommand.exclusive` (three uses, `--plan` beside other options) goes through `refuse`; `StartAnswers.documentsMode` throws `new IllegalArgumentException("--copy and --move exclude each other")`, whose literal text reaches stderr with exit 1 (confirmed by `pm-operator/src/test/java/de/planmarshall/operator/StartDialogueTest.java:842-848`, which expects exit 1 and "exclude each other"). `--watch` beside `--json` is refused with exit 1 by design (`01-commands.adoc:259`) and is not part of this finding.
- Expected: Two flags that exclude each other are refused the same way on every verb, with a catalogue text.
- Why: `doc/specification/cli-and-security/01-cli-and-installer.adoc:188` (texts from the catalogue); picocli 4.7.7 manual "8.1. Mutually Exclusive Options" at `picocli-manual-4.7.7.txt:2904-2906`. Where the design fixes an outcome it wins; it fixes none for these pairs, see question 2 of reader x1-picocli-tree in `questions-all.md`.
- Same pattern, found by another reader (g01-commands-a, Options that exclude each other are resolved by silent precedence): `point()` returns the first of `now`, `afterPhase`, `afterTask`; `SettingsCommand` takes   `remove` and drops `set`; `--copy` and `--move` are both handed on. Only three pairs are checked, by hand   (`ActionSupport.contradicts`). The module has no `@ArgGroup`.
- Same pattern, found by another reader (g03-commands-c, Options that exclude each other are checked by hand with different exit codes, or not at all): `--close-pr`/`--keep-pr` are refused by `ActionSupport.contradicts`, which prints its own line and   returns `2`; `--copy`/`--move` are refused in `StartDialogue.run` with exit `1`. Nothing checks the others: `needs`   with `--all` ignores `--page`, and with `--all --json` prints one page only (`if (all && !json)`); `reports read`   with ids and `--all` ignores the ids; `answer` sends option and words together. `--page 0` and a negative page are   read as page 1. The module has no `@ArgGroup` at all.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x1-picocli-tree-14, g01-commands-a-14, g03-commands-c-10
- Cluster: C1

### CC-173 · minor · Exit code 3 is produced in thirty catch blocks; the handler maps an escaping `MissingInputException` or `StartLeftException` to 1
- Area: 5 Refusals and exit codes
- Where: any verb whose dialogue lets `StartPrompt.MissingInputException` or `StartPrompt.StartLeftException` leave `call()`; I did not find such a verb, the group readers hold the files
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:531-558`, `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java:433`, `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java:506`, `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java:42`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java:94`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:71-74`, `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:59`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:94`
- What the code does: `handleExecutionException` knows the interrupt (130), `OperatorSecurityException` (4) and `OperatorRefusedException` (1); everything else, the two unchecked exceptions of "not finished" included, is `<verb>: <message>` with exit 1. The 3 is returned by each command that catches them (30 catch sites) or as a literal (13 `return 3;` in `*Command.java`). The number itself is defined four times (`StartPrompt.EXIT_NOT_FINISHED`, `ProjectCommand.EXIT_NEEDS_INPUT`, `AcceptEditCommand.EXIT_NEEDS_INPUT`, `StartDialogue.EXIT_MISSING_INPUT`) and the usage code three times (`ActionSupport.EXIT_USAGE`, `AcceptEditCommand.EXIT_USAGE`, `CommandLine.ExitCode.USAGE`) beside nine literal `return 2;`. No `setExitCodeExceptionMapper`, no `IExitCodeGenerator`.
- Expected: The mapping of "not finished" to 3 holds in one place, so a verb that forgets the catch still exits 3.
- Why: `doc/design/terminal-client/01-commands.adoc:301-302` (code 3); picocli 4.7.7 manual "9.3. Exception Exit Codes" at `picocli-manual-4.7.7.txt:3845-3852` ("applications can configure a IExitCodeExceptionMapper to map a specific exception to an exit code").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x1-picocli-tree-15
- Cluster: C1

### CC-174 · minor · `epic next` installs a resource bundle of its own that the root replaces
- Area: 6 Help and usage texts
- Where: `pm-operator epic next --help` (the texts are right; the mechanism is dead)
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:787-791`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:800-807`, `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:832-855`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:338`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:561-566`
- What the code does: `NextCommand.bindSpec` (a `@Spec` method) sets `built.resourceBundle(new CatalogueBundle(…, optionKeys()))`, with the keys collected by reflection over `NextCommand.class.getDeclaredFields()`. Both `rootCommandLine` and `commandLine` then call `applyResourceBundle`, which sets the whole catalogue on every sub-command, this one included; the catalogue holds the same three keys. So a third way of supplying descriptions exists for one command and has no effect; in the native image the reflective field scan works only because picocli-codegen registers exactly the annotated fields.
- Expected: One way the descriptions reach picocli.
- Why: `PmOperator.java:331` "every registered verb, each with the operator's texts"; CC-168.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x1-picocli-tree-17
- Cluster: C1

### CC-175 · minor · The root's no-argument constructor and its `context == null` branch are reached by no call
- Area: 8 Scoped values and the factory (12 Java rules)
- Where: none
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:87`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:101-104`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:113-117`
- What the code does: `public PmOperator()` passes `null`, the field is `@Nullable`, and `call()` returns 0 without doing anything when it is null. Both constructions of the root pass a context (`PmOperator.java:293`, `:334`), and no source or test calls `new PmOperator()`. `call()` is also the one of 104 that declares `throws Exception` (93 declare `IOException`, 10 nothing).
- Expected: The root has the one constructor the factory rule of the module uses, and a non-null context.
- Why: `CLAUDE.md` Code Standards "final fields, package-private over public where possible" and "Never catch or throw generic `Exception`/`RuntimeException` in production code"; brief, Severity ("a branch no call reaches is a minor finding of its own").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x1-picocli-tree-18
- Cluster: C9

### CC-176 · minor · Four places read the process environment directly although the context carries it
- Area: 8 Scoped values and the factory
- Where: the console's secret prompt, the find field, the window title; no visible effect in the binary, where both are the same map
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:2152`, `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:492`, `pm-operator/src/main/java/de/planmarshall/operator/TerminalTitle.java:42`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java:478`, `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java:195`, `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:491-493`
- What the code does: `OperatorContext.system()` takes `System.getenv()` once and every command gets the context through the factory; `AsciiOutput`, the gate and the terminal capability read `context.environment()`. These four call `System.getenv()` again, so under a context built with another environment (every test, and a console run started with one) the ASCII decision of the prompt and the title is made from the real process environment.
- Expected: The environment is read from the context everywhere.
- Why: the audit's rule for area 8, "how a command gets its context: one way, bound once at the root"; `OperatorContext.java:195` is that one binding.
- Same pattern, found by another reader (g01-commands-a, `FindCommand.readField` reads the process environment beside the context): `return readField(reader, System.getenv(), prompt)`. Every other place of the list takes the   environment from `context.clientEnvironment()` or `context.environment()`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x1-picocli-tree-19, g01-commands-a-22
- Cluster: C9

### CC-177 · minor · `printAboveIfOpen` after `stop()` returns before the closed terminal is touched; the catch the test is named for is never reached
- Area: tests (10 JLine)
- Where: a notice of the event stream that arrives while the console leaves
- Evidence: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleEventsTest.java:454-466`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:1362-1373`
- What the code does: the test closes the terminal, calls `console.stop()` (line 464) and asserts only
  `assertDoesNotThrow(() -> console.printAboveIfOpen(reader, line))` (line 465). `stop()` sets `running` to false,
  and `printAboveIfOpen` begins with `if (!running.get()) { return; }` (1363-1365): `reader.printAbove` is not
  called, so the closed terminal plays no part. The branch that exists for a closed terminal,
  `catch (IllegalStateException exception) { if (running.get()) { throw exception; } }` (1368-1372), is not run.
- Expected: one test in which `printAbove` is reached on a closed terminal, so that the catch and its rethrow while
  running are what decides the result.
- Why: the test passes with the guard alone and with the catch alone; only removing both fails it. A grep for
  `printAboveIfOpen` in `src/test` finds this test only.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x2-tests-2
- Cluster: C10

### CC-178 · minor · "Esc leaves the field with nothing sent" types no name, so the match it excludes cannot appear whatever Esc does
- Area: tests
- Where: `pm-operator` console, `/` then Esc
- Evidence: `pm-operator/src/test/java/de/planmarshall/operator/FindCommandTest.java:835-843`
- What the code does: the input is `"/\n\u001b"` and the only assertion is
  `assertFalse(output.contains("Fix Relay Transport"), output)` (line 841). No search text is typed, and the sibling
  test at 824-833 shows that an empty field is refused ("Type a name to look for."), so the title of the match is
  absent with or without a working Esc, and also when the console wrote nothing.
- Expected: a positive control beside the negative claim, as the next test has it (`assertTrue(output.contains(FIELD_PROMPT), output)`,
  line 854), and an input that would list the match if Esc did not leave.
- Why: holds for any handling of Esc because the excluded text needs a query that the test never types. Beside it,
  `FindCommandTest.java:711` (`assertNull(FindCommand.readField(readerOf("\u001b"), ""))`) does cover Esc on the
  field's reader, hence minor.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x2-tests-3
- Cluster: C10

### CC-179 · minor · The ended row at 80 columns is asserted only by the text the test filtered for
- Area: tests (11 full-screen views)
- Where: `pm-operator plans`, `E`, terminal 80 columns wide
- Evidence: `pm-operator/src/test/java/de/planmarshall/operator/OverviewFullScreenTest.java:539-572`
- What the code does: the line is taken with `.filter(candidate -> candidate.contains("Relay drops events on reconnect")).findFirst().orElseThrow()`
  and then asserted with `assertTrue(line.contains("Relay drops events"), line)`: a substring of the filter's own
  text. The assertions on the outcome, the kind and the facts stand inside `if (columns >= 100)`; the source is
  `@ValueSource(ints = {160, 120, 100, 80})`.
- Expected: at 80 columns an assertion on what the row keeps and what it drops there.
- Why: line 565 holds for every line the filter returns; for the value 80 the display name ("the ended row draws
  the outcome in the state cell, the kind and title, and the facts") is checked by nothing after the wait.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x2-tests-4
- Cluster: C10

### CC-180 · minor · "a level without a snapshot says it could not read one" asserts only that the row's text is not null
- Area: tests (11 full-screen views)
- Where: `pm-operator system` when the snapshot cannot be read
- Evidence: `pm-operator/src/test/java/de/planmarshall/operator/system/SystemLevelTest.java:248-263`, `pm-operator/src/main/java/de/planmarshall/operator/system/SystemLevel.java:318-321`
- What the code does: `assertEquals(1, rows.size())` and `assertNotNull(rows.getFirst().line())`. The row is
  `TuiRow.leaf("sys:unavailable", MessageCatalogue.format(locale, "operator.system.load_failed", Map.of()))`, a
  `String` that is never null.
- Expected: the row's text is compared with the catalogue's sentence ("Failed to load the system view; reload with
  r.", `pm-api/src/main/resources/messages/system.en.properties:320`).
- Why: holds for any text. A grep of `src/test` for the sentence, its German form and `sys:unavailable` finds no
  other assertion on it.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x2-tests-5
- Cluster: C10

### CC-181 · minor · "the epic view closes rows" asserts `assertNotNull` on a method that returns non-null for every non-null row
- Area: tests
- Where: epic view, `←` on a section or a workstream
- Evidence: `pm-operator/src/test/java/de/planmarshall/operator/ControlDialoguesTest.java:1242-1252`, `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java:304-320`
- What the code does: `assertNotNull(view.closeRow(EpicViewLevel.SOURCES_ID))` and the same for the workstream
  row. `closeRow` returns null only for a null argument; every other path returns the row id, the workstream's id or
  `SUMMARY_ID`.
- Expected: the row the selection goes to, and that the closed rows have left `rows(...)`.
- Why: cannot fail for a non-null argument. The behaviour is covered beside it
  (`epicview/EpicViewLevelTest.java:443-466` compares the returned ids), hence minor.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x2-tests-6
- Cluster: C10

### CC-182 · minor · `everyKindIsGrouped`: the loop over all kinds cannot fail, and `OVERDUE` is in none of the lists that can
- Area: tests
- Where: overview, band "What needs you", an overdue hold
- Evidence: `pm-operator/src/test/java/de/planmarshall/operator/overview/ProjectsOverviewLevelTest.java:83-104`
- What the code does: `assertNotNull(ProjectsOverviewLevel.groupOf(kind), "no group for " + kind)` for every kind;
  `groupOf` is an exhaustive `switch` over the enum that returns a constant (`OverviewGroup.of`, lines 66-73 of
  `OverviewGroup.java`), so null is not a possible answer. The lists that compare a group name thirteen of the
  fourteen kinds; `OVERDUE` is missing from the `UNBLOCK` list.
- Expected: every kind is compared with its group, `OVERDUE` included.
- Why: holds for any grouping because a missing case would not compile and a wrong one is not null; for `OVERDUE`
  the display name ("belongs to exactly one group by its constant") is asserted by this loop only.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x2-tests-7
- Cluster: C10

### CC-183 · minor · The start budget of PM-TECH-3 is asserted only on the native image; on the packaged JAR the test named for it cannot fail on the budget
- Area: tests
- Where: `pm-operator status`, start-up to the first request
- Evidence: `pm-operator/src/test/java/de/planmarshall/operator/PmOperatorProcessIT.java:119-147`
- What the code does: `if (binary.nativeImage()) { assertTrue(pass, "median start-up to first request " + …); }`.
  In a run of `-Pintegration-tests` without `-Pnative` the binary is the packaged JAR and the test "sends the first
  request of status within the start budget (PM-TECH-3)" checks that a request arrives and the exit code is 0,
  writes `pass=false` to the verification result if the budget is missed, and stays green.
- Expected: the test either asserts the budget or says in its name and outcome that it only measured (an
  assumption that reports a skip instead of a pass).
- Why: an `if` around the only assertion the display name stands for. The native job runs it with the assertion
  (`.github/workflows/native-image.yml:76`), so the budget is guarded there; hence minor.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x2-tests-8
- Cluster: C10

### CC-184 · minor · "the overview leaves the input on the prompt line" is satisfied by an empty output
- Area: tests
- Where: `pm-operator config`
- Evidence: `pm-operator/src/test/java/de/planmarshall/operator/ConfigCommandTest.java:1509-1517`
- What the code does: `execute("config");` without looking at the exit code, then
  `assertFalse(out.toString().endsWith("\n"), out.toString())`.
- Expected: the exit code and the prompt text the line ends with are asserted, so that a run that printed nothing
  fails.
- Why: holds when the verb fails and writes to the error writer only, because an empty string does not end with a
  newline.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x2-tests-9
- Cluster: C10

### CC-185 · minor · Test classes that take input data from hand-written literals and carry no `@EnableGeneratorController`
- Area: tests (`CLAUDE.md` rule)
- Where: three clear cases, 81 files without the annotation in all
- Evidence: `pm-operator/src/test/java/de/planmarshall/operator/RolesCommandTest.java:49`, `pm-operator/src/test/java/de/planmarshall/operator/planview/ChangesLevelTest.java:31`, `pm-operator/src/test/java/de/planmarshall/operator/dialogue/ChoicePromptTest.java:60`
- What the code does: none of the three files names `Generators` or `@EnableGeneratorController` (grep count 0 in
  each); ids, role names and typed answers that the test passes in are literals.
- Expected: input from `Generators`, the class annotated; literals only where they are the expectation.
- Why: `CLAUDE.md` Code Standards: "Input test data comes from `Generators` (`de.cuioss.test:cui-test-generator`),
  and every test class that takes input data carries `@EnableGeneratorController`; a hand-written literal is not
  input." Rated minor because nothing a user reaches changes; by the letter of the brief's table a broken rule of
  `CLAUDE.md` could be read as blocker, which the main run decides. The other 78 files without the annotation were
  not judged: many are catalogue guards, transcript comparisons and fixtures-as-expectation where the literal is
  the contract. No file uses `Generators` without the annotation (173 files use it, all annotated).
- Status: new
- Old id: none (baseline=none)
- Main run: The finding is about the three test classes named. The other 78 test files without the annotation were listed by search and not judged; they are not part of this finding. Whether a fixed id handed to a verb is input data in the sense of the rule is a question of the reader (`questions-all.md`, x2-tests 1), so the rule is not counted as broken by the letter.
- Second look: not needed (never a blocker or major)
- Reader: x2-tests-10
- Cluster: C10

## Findings: polish

### CC-186 · polish · Comments that no longer say what the code does
- Area: 12 Java rules (documentation)
- Where: no single call; see the evidence
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/OperatorVerbs.java:27`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:50-76`, `pm-operator/src/main/java/de/planmarshall/operator/package-info.java:11-13`, `pm-api`, `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:60-61`, `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:82`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:45-46`, `pm-api/src/main/resources/messages/operator.en.properties:1046`, `pm-api/src/main/resources/messages/operator.en.properties:1069`
- Expected: the package and class comments describe the package as it is.
- Why: `CLAUDE.md` Code Standards, "Every package has a `package-info.java` with Javadoc; every public type is
  documented".
- Same pattern, found by another reader (x1-picocli-tree, A stale count in `OperatorVerbs` and four catalogue keys picocli never asks for): The Javadoc says "the 25 registered ones"; the root registers 27. The catalogue holds `pm-operator.--tui.description` beside the key the option names (`pm-operator.option.tui`), and `plan.description`, `catalogue.description` with `catalogue.show|set|unset|enable|disable.description` and `operator.config.check.description`: picocli asks for `<qualified name>.usage.description` and, for an option, its `descriptionKey` and its names without hyphens, so none of these is ever looked up.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g01-commands-a-25, x1-picocli-tree-20
- Cluster: C9

### CC-187 · polish · `SystemCommand` is public with public statics; `--project .` is tested again after it was resolved
- Area: 12 Java rules
- Where: internal
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java:58`
- What the code does: `public final class SystemCommand` (:58) with `public static String formatBytes` twice (:471, :480) that only forward to `SystemFormatting`; `StatusCommand` beside it is package-private (`StatusCommand.java:70`). `".".equals(project)` is checked in `StatusCommand.java:198`, `:281`, `:299`, `:373`, `:399`, `:574` and `SystemCommand.java:185`, `:259`, although `ProjectSelector.rewrite` replaces `.` before parsing. `RolesCommand.java:115` reads an `err` it does not use.
- Expected: package-private where nothing outside the package needs it; one place that knows `.`.
- Why: `CLAUDE.md` Code Standards: "package-private over public where possible".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g02-commands-b-21
- Cluster: C9

### CC-188 · polish · Printed columns are padded by `String.length()` and `%-Ns`, not by the display width the module computes
- Area: 11 width of a character in one place
- Where: `sweep`, `enrol-harness`, `accept-edit`, `questions`, `reports`, the work lists of `plan`/`epic`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java:106`, `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java:212-213`, `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java:239-242`, `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java:93`, `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java:135`, `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java:162`, `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java:208-210`, `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:473`
- What the code does: `var padding = Math.max(1, 37 - label.length());`, `"%-" + labelWidth + "s%-" + VALUE_WIDTH + "s%s%n"`,
  `safe.length() <= VALUE_WIDTH`, `out.printf("  %-6s %-15s %s%n", id, scope, …)`. The labels are catalogue texts and
  runtime texts. `ReportsCommand` measures the rest of the same row with `TuiLayout.displayWidth` (211-216).
- Expected: one measure of width for every printed column.
- Why: brief, area 11 ("the width of a character computed in one place"); `TuiLayout.displayWidth` is that place in this module.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g03-commands-c-20
- Cluster: C8

### CC-189 · polish · The answer dialogue reads the terminal width once; the prompt wraps at the live width
- Area: 10 JLine (resize)
- Where: `answer <id>`, after the terminal was resized while the dialogue is open
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:153-154`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:992`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:865`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:2049`, `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java:2080`
- What the code does: `columns = terminal.getColumns() > 0 ? terminal.getColumns() : PromptWrap.DEFAULT_WIDTH;` is set
  once in `handleInteractive`; the option rows (2080), the part line (2049) and the read-back use it. `promptRow` wraps
  with `reader.getTerminal().getColumns()` at every prompt (865).
- Expected: one width per printed block, the terminal's at the time it is printed.
- Why: `doc/design/terminal-client/14-transcripts-decisions.adoc:42`: "The prompt wraps between its keys at the terminal's width".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g03-commands-c-21
- Cluster: C6

### CC-190 · polish · `sweep` says that the runtime serves no sweep on stdout and exits 1
- Area: 5 Refusals
- Where: `pm-operator sweep` against a runtime whose answer carries neither `items` nor `residue`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java:91-96`
- What the code does: `out.println(MessageCatalogue.get(locale, "operator.cleanup.sweep_unavailable")); out.flush(); return 1;`.
- Expected: a line that ends the verb with `1` goes where the other refusals of the module go, stderr.
- Why: the module's own rule as `AcceptEditCommand.java:331` states it ("The decline is a refusal of the act: its line
  goes to stderr (03-dialogues.adoc#refusals)"); `doc/design/terminal-client/01-commands.adoc:295-296`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g03-commands-c-22
- Cluster: C4

### CC-191 · polish · `StartAnswers` keeps a check no call reaches and a second way to fill it
- Area: 12 Java rules
- Where: no call
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/StartAnswers.java:74-77`, `pm-operator/src/main/java/de/planmarshall/operator/StartAnswers.java:116-119`, `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:156-159`
- What the code does: `documentsMode()` throws `new IllegalArgumentException("--copy and --move exclude each other")`,
  an English literal, but `StartDialogue.run` refuses `copy && move` with a catalogue text before any state reaches
  `documentsMode()`. `parameter(name, value)` has no caller in `RecipeCommand`, which writes `answers.parameters`
  directly (116); the class mixes three `with…` setters with direct writes to its package-visible, non-final fields.
- Expected: one way to fill the carrier and no unreachable refusal.
- Why: `CLAUDE.md` Code Standards ("prefer records, … final fields"); brief, an unreachable branch.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g03-commands-c-23
- Cluster: C9

### CC-192 · polish · `SecretReader` clears `ISIG` a second time; JLine 4.7.1's raw mode already does
- Area: 10 JLine
- Where: `pm-operator credentials set <key>`, the secret prompt
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/SecretReader.java:84-90`
- What the code does: after `terminal.enterRawMode()` it reads the attributes back, sets
  `Attributes.LocalFlag.ISIG` to false and writes them again, with the comment "A terminal that keeps ISIG turns
  Ctrl+C into a signal".
- Expected: the comment and the extra `setAttributes` match the library version the build uses.
- Why: JLine 4.7.1 `src/AbstractTerminal.java:289-301`: `enterRawMode` clears
  `EnumSet.of(LocalFlag.ICANON, LocalFlag.ECHO, LocalFlag.IEXTEN, LocalFlag.ISIG)`. Harmless; the restore at
  `SecretReader.java:95-97` is right.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g04-context-refusals-15
- Cluster: C5

### CC-193 · polish · Utility classes by hand, a Javadoc written twice, a Sonar rule switched off
- Area: 12 Java rules
- Where: no single call; see the evidence
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/ConsolePrompt.java:31-43`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:47-86`, `pm-operator/src/main/java/de/planmarshall/operator/ConsoleStatusBlock.java:35-44`, `pm-operator/src/main/java/de/planmarshall/operator/ChatStreamFollower.java:276-287`
- What the code does: three classes of static methods are `final class` with a private constructor, where `InterruptKey` and `TypedAhead` of the same package use `@UtilityClass`. `takePendingEnded` has two Javadoc blocks, the first of them orphaned, and `@SuppressWarnings("java:S8491")`.
- Expected: `@UtilityClass`; one Javadoc; the finding fixed or dismissed on the operator's word.
- Why: `CLAUDE.md` Code Standards "Lombok (`@UtilityClass`, `@Value`, `@Builder`)".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g05-22
- Cluster: C9

### CC-194 · polish · The bounded read exists twice, and the second copy has lost the clamp the first one explains
- Area: 12 Java
- Where: `runtime stop|restart|upgrade` snapshot
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeActDialogue.java:349`
- What the code does: `reader.join(bound.toMillis())`; `EntryFlow.bounded` has `thread.join(Math.max(1L, bound.toMillis()))` with the comment "A bound below a millisecond rounds to 0, which joins forever" (`EntryFlow.java:1010-1012`).
- Expected: one helper.
- Why: the comment of `EntryFlow.java:1010-1011`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g06-root-dialogues-24
- Cluster: C9

### CC-195 · polish · The typed word `Enter` accepts a multiple choice
- Area: 5
- Where: any `askMulti` prompt
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java:514`
- What the code does: `if (line.isEmpty() || "Enter".equalsIgnoreCase(line))` returns the selection; the word is not among the keys the prompt offers.
- Expected: an input the prompt does not offer is answered with the keys offered.
- Why: `doc/design/terminal-client/03-dialogues.adoc:53`.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-19
- Cluster: C6

### CC-196 · polish · Texts of the speech role fall back to the word "Done"
- Area: 6 Texts
- Where: `roles.speech`, a text key missing in a pack
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:1715-1720`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:690`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:700`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:709`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:715`
- What the code does: `stepText` is the lookup of a step's name and returns `onboard.step.done` for a missing key; `readSpeechChoice`, `readModelFile` and `readProviderField` use it for prompt labels, so a missing label would read "Done".
- Expected: a label lookup of its own, without the step's fallback.
- Why: `CLAUDE.md` Code Standards / the catalogue as the one source of a text (`doc/design/shared/texts-and-languages.adoc`).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-20
- Cluster: C6

### CC-197 · polish · A run that answers 32 states by itself returns the last one without a word
- Area: 5
- Where: `config <aspect>` with arguments that keep answering
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java:210`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java:228-229`
- What the code does: `while (steps++ < MAX_STEPS)` ends with `return current;`; `enter` of the same class refuses in that case (`operator.config.settings_not_reached`, line 288-289), `advance` does not, so under `--no-input` the state reaches a dialogue that then asks.
- Expected: the bound is reported as a refusal, as in `enter`.
- Why: consistency with line 288-289 of the same class; `doc/design/terminal-client/03-dialogues.adoc:301` (`--no-input` never asks).
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-21
- Cluster: C6

### CC-198 · polish · Small things in `WorkActionsClient`
- Area: 12
- Where: plan settings with a refused value; a plan's decisions on a runtime without the plan-scoped list
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java:265`, `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java:111`, `pm-operator/src/main/java/de/planmarshall/operator/dialogue/OnboardingSource.java:31`
- What the code does: `(int) revision` narrows the `long` revision the caller passed; the query value of `?plan=` is encoded with the path-segment encoder; `@SuppressWarnings("java:S1075")` stands on `OnboardingSource` alone, while `AspectRunSource`, `ProjectOnboardingSource` and `WorkActionsClient` carry the same kind of path literal without it.
- Expected: the revision keeps its type; a query value is encoded as one; the suppression is either needed everywhere or nowhere.
- Why: `CLAUDE.md` Build: "fix deprecations and warnings, don't suppress them".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g07-22
- Cluster: C9

### CC-199 · polish · Comments and Javadoc that say something else than the code
- Area: 12 Java rules
- Where: reading the package
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/package-info.java:13-20`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:328-329`, `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java:369-382`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java:548`, `pm-operator/src/main/java/de/planmarshall/operator/tui/Style.java:27`
- What the code does: `package-info` says `TuiLayout` and the other model classes "have no dependency on a terminal" and that `TuiScreenDriver` "is the only class that talks to JLine"; `TuiLayout` (17-20), `RowLayout` (15), `Glyphs` (16) and `TerminalCapability` (14) import `org.jline`. The `WINCH` comment says the default "would interrupt the process"; JLine's default does nothing (`library/jline-4.7.1/src/AbstractTerminal.java:230-236`). The Javadoc of `commandLine` (369-379, with `@param columns`) stands on the record `CommandCells`. `label` documents `kind` as "or `null`" in a `@NullMarked` package without `@Nullable`. The record `Style` documents neither component.
- Expected: the comment states what the code does.
- Why: `CLAUDE.md` Code Standards "every public type is documented".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g08-tui-12
- Cluster: C9

### CC-200 · polish · The sequence that leaves the alternate screen is written three times; `BodyLine` is a class of two final fields
- Area: 12 Java rules
- Where: reading the package
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:410-412`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:595-597`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:634-636`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java:523-531`
- What the code does: `keypad_local`, `cursor_normal`, `exit_ca_mode` and the flush are repeated in `leaveForSuspend`, `suspend` and `restoreImmediately`, each with its own handling of `alternateActive`. `BodyLine` is a `private static final class` with two final fields and a constructor.
- Expected: one method leaves the screen; a data carrier is a record.
- Why: `CLAUDE.md` Code Standards "prefer records".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g08-tui-13
- Cluster: C9

### CC-201 · polish · `run` hands an unavailable terminal to the driver, which checks the size alone
- Area: 10 JLine
- Where: no caller reaches it: all five callers ask `TuiScreenDriver.availability` first
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:377-381`, `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java:311-325`
- What the code does: when `canOpenFullScreen` is `false`, `run` starts `driver.run(this::buildScreen, _ -> false)`.
  The driver refuses for width and height only; for `NON_INTERACTIVE`, `DUMB_TERMINAL` or `CONFIGURED_OFF` it would
  enter raw mode and the alternate screen with an empty stack and leave on the first key.
- Expected: the branch returns the verdict without a driver.
- Why: `doc/design/terminal-client/15-overview.adoc:589-590` ("refuses before it draws: no alternate screen is entered").
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g09-overview-app-17
- Cluster: C7

### CC-202 · polish · Javadoc that names what is not there
- Area: 12 Java rules (documentation)
- Where: no call
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java:207-212`, `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:904-910`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java:205-212`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java:226-230`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java:267`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java:275`, `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java:32`, `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java:229-231`
- What the code does: `statusGlyph(WorkRow row)` documents a `@param locale` it does not have;
  `printedNeedsRow(int number, …)` documents no `number`; `offTrack` documents neither `value` nor `threshold`, `signal`
  no `locale`; the public `formatOutcome` and `formatDeliverableState` have no Javadoc; `EndedWorkLevel` links
  `15-overview.adoc#ended-work`, the anchor is `#ended`; `lifecycleLine` cites `system.adoc#lifecycle` with
  `draining · 2 plans finish`, the design's line is `draining · 2 left` (`25-system.adoc:76`).
- Expected: the Javadoc names the parameters and the anchors that exist.
- Why: `CLAUDE.md` Code Standards "every public type is documented"; skill `pm-dev-java:javadoc` is the reference.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-19
- Cluster: C9

### CC-203 · polish · The package says its classes never talk to the runtime; `PlanChangeSizes` does
- Area: 12 Java rules (package documentation)
- Where: `plan <plan_id>`, `d`; `plan <plan_id> --changes`
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/planview/package-info.java:17-19`, `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanChangeSizes.java:82-94`
- What the code does: the package text reads "They never talk to the runtime themselves"; `PlanChangeSizes.probe` sends
  `GET /api/v1/plans/{id}/process` and parses the answer, and `sizeOf` takes a `RuntimeClient`.
- Expected: the package text and the classes agree.
- Why: `CLAUDE.md` Code Standards "Every package has a `package-info.java` with Javadoc".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-20
- Cluster: C9

### CC-204 · polish · Small leftovers in the models
- Area: 12 Java rules (final fields, unused parts)
- Where: no call
- Evidence: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java:106`, `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java:142-145`, `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java:279`, `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java:432-435`, `pm-operator/src/main/java/de/planmarshall/operator/system/SystemLevel.java:295`, `pm-operator/src/main/java/de/planmarshall/operator/system/SystemLevel.java:373`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java:40-44`
- What the code does: `endedNote` is assigned once, after `this(clock, epic)`, and is not `final`;
  `toggle(@Nullable String rowId, String locale)` never reads `locale`; `lastRowId` builds every row with the literal
  locale `"en"` to learn one id; `SystemLevel.footer` computes `byTarget` again beside `nextGroupBy()` and `lockRows`
  repeats the literal `"locks_held"` that `SystemView.KINDS_LOCK` holds; the class comment of `ProjectWorkLevel` tells
  the history of a Sonar suppression instead of the class.
- Expected: final where a field is set once; no parameter, literal or comment that carries nothing.
- Why: `CLAUDE.md` Code Standards "final fields".
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: g10-levels-21
- Cluster: C9

### CC-205 · polish · Assertions on a value that cannot be otherwise
- Area: tests
- Where: four places beside real assertions
- Evidence: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiViewStackTest.java:209`, `pm-operator/src/test/java/de/planmarshall/operator/actions/ActionMenusTest.java:345`, `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutTest.java:366`, `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutTest.java:370`, `pm-operator/src/test/java/de/planmarshall/operator/overview/ProjectsOverviewLevelTest.java:618`
- What the code does: `assertNotNull(empty)` on `var empty = new TuiViewStack()`; `assertNotNull(de.selected())`
  where `ActionsMenu.selected()` is `entries.get(selected)` (`ActionsMenu.java:94-96`); `assertEquals(first, first)`
  and `assertNotNull(first)` on a built `RowLayout`; `assertTrue(index >= 0)` on
  `rows.indexOf(rows.stream().filter(...).findFirst().orElseThrow())`, an element just taken from that list.
- Expected: the line is removed or replaced by what the test means (in `TuiViewStackTest` "no act throws" is
  already said by the calls above it).
- Why: each holds for any behaviour of the code under test: a fresh object, an element of the list it was taken
  from, a getter that cannot answer null.
- Status: new
- Old id: none (baseline=none)
- Second look: not needed (never a blocker or major)
- Reader: x2-tests-11
- Cluster: C10

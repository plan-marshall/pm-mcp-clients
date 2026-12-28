# Every question the readers wrote (the ten that change the most are in report.md)

Pin fbf90c2ef. A reader id such as `g05-3` is resolved to its `CC-` id in the `Reader:` line of `findings.md`. Short forms the readers use: `OP/` and `O/` are `pm-operator/src/main/java/de/planmarshall/operator/`, `T/` is `doc/design/terminal-client/`, `SPEC` is `doc/specification/cli-and-security/01-cli-and-installer.adoc`.

## g01-commands-a

1. **The exit code of an input the verb refuses itself.** `01-commands.adoc:296` gives `1` to "a refusal the client
   makes itself", `:299` gives `2` to "an unknown … option value", the staged `PLAN-UI3-15` says "each local refusal
   has its own cause and exit code 2", and `:197` says an empty `find` text is refused "never with a usage line". The
   code uses `1`, `2` and both ways of printing (finding 12). Proposals: (1) `2` for every value the verb could have
   rejected at the parse (closed sets, counts, exclusive flags), `1` for a state the runtime or the machine is in;
   (2) `1` for everything the verb words itself; (3) keep per verb. Recommendation: (1), stated in the exit-code table.
2. **`find` and a project match.** The design says `project <id>`, the code and its comment say `projects --filter
   <id>` on purpose (finding 8). Proposals: (1) the design's command; (2) change the design to the explorer opened at
   that project. Recommendation: (1); `project <id>` exists and prints the project.
3. **`-h` on sub-verbs.** The root takes `-h` and `--help`, every sub-verb only `--help` (`PmOperator.java:372`); the
   design names only `--help`. Proposals: (1) leave; (2) add `-h` to the shared help option. Recommendation: (1)
   unless `-h` is free in every verb.
4. **Options beyond the design** (`--force`, `--agree`, `--task`, `-f`, `--project` on the decomposition verbs,
   finding 24): list them in `01-commands.adoc`/`19-actions.adoc`, or remove them? Recommendation: list `--agree`,
   `--force` and `--project`, which change what happens; drop the aliases `--task` and `-f`.
5. **`plan --json` without an id** reads `/api/v1/plans` (`PlanCommand.java:300`); `01-commands.adoc:245` says "the
   active plans across `GET /api/v1/projects` and `GET /api/v1/projects/<project_id>`". Which is the contract?

## g02-commands-b

1. Bare `pm-operator credentials`, `roles`, `runtime` print the usage and exit 0 (`CredentialsCommand.java:114-117`, `RolesCommand.java:92-95`, `RuntimeCommand.java:81-84`). picocli 4.7.7 manual "17.17. Required Subcommands" (`picocli-manual-4.7.7.txt:8893-8899`) would make this a usage error. Proposals: (a) keep exit 0 with the usage; (b) exit 2 "missing subcommand". Recommendation: (b), since the design's exit 0 means "done" or "a read answered".
2. `web enable|disable --port` has `defaultValue = 7420` (`WebCommand.java:130-132`, `:158-160`), so the client cannot tell "not given" from "given" and always names a port. Proposals: (a) keep; (b) no default, the runtime's configured `web.port` holds when the option is absent. Recommendation: (b), `01-cli-and-installer.adoc:301` speaks of `<web.port>` as the configured value.
3. `02-levels.adoc:75` says "`--plan ?` lists the live plans, of the project given with `--project`", while `config show|set|unset` refuse `--project` together with `--plan` as two levels (`ConfigCommand.java:1089-1090`). Proposals: (a) the design is right and `--plan ?` with `--project` is allowed; (b) the code is right and the design line changes. Recommendation: (a).
4. `roles qualify` answers a 202 (pending) with exit 1 (`RolesCommand.java:369-374`); my design documents state no exit code for it. Proposals: (a) 0 — accepted; (b) 3 — not finished; (c) keep 1. Recommendation: (b).
5. `SystemCommand` has no `@ReadVerb` while `StatusCommand` has (`StatusCommand.java:69`); the marker decides which commands a stored report detail may name (`ReportsCommand.java:555`). `25-system.adoc:36` calls `system` "a read, like `status`". Proposals: (a) mark it; (b) leave it out on purpose and say so in the class. Recommendation: (a).
6. `status --by-epic` exists beside `--by epic` (`StatusCommand.java:116`); `01-commands.adoc:102` does not list it, `:257` names it as a view-only option. Proposals: (a) list it in the verb line; (b) remove the second spelling. Recommendation: (b), pre-1.0 without shims.
7. Exit code of an option combination the verb does not take (findings 4, 10, 11, 16): today 1, a literal 2, or silence. Proposal: always the usage error 2 of picocli. Recommendation: yes; it matches `01-commands.adoc:296-297`.

## g03-commands-c

1. **`plan cancel|abandon` without `--close-pr` and `--keep-pr`** (finding 12): the design names both flags and no default; the code closes the pull request.
   1. Closing is the default; say so in `19-actions.adoc` and the help, and drop `--close-pr` or keep it as the explicit form.
   2. Keeping is the default (the less destructive one).
   3. The direct verb asks, as the dialogue does, and stops with `3` under `--no-input`.
   Recommendation: 3, because the dialogue has no preselection and closing a pull request is seen by others.
2. **Decisions the terminal has no transcript for** (findings 5, 14): parts of the types several options and value, and option keys that equal a dialogue key.
   1. The terminal answers one-option parts only and says so for the others (nothing sent, the web app named).
   2. The terminal gets forms for several options (toggle by number) and a value.
   3. For the keys: option keys are restricted by the contract (digits, or never a single letter), or the option wins in the dialogue as in the direct form.
   Recommendation: 1 now with 2 as a plan; for the keys the contract's restriction, since a prompt that shows `l` twice cannot be read either way.
3. **`enrol-harness --yes`**: `-y/--yes` records the enrolment without the confirmation (`EnrolHarnessCommand.java:70-72`, `:115`), also when the digest changed, which the specification calls the re-baseline of a tampered enrolment (`02-operator-channel.adoc:164`, "they show the path, version, and digest for confirmation"). `harness install|update` reject `--yes` for a weakening change (`01-cli-and-installer.adoc:381`).
   1. Keep: the gate (terminal, no agent) is the protection.
   2. Reject `--yes` when a recorded digest differs.
   Recommendation: 2, by the rule the installer already follows.
4. **`java.io.IOError` at a JLine read** (finding 17): JLine documents it, `java-core` forbids catching an `Error`.
   1. Catch it in the one place that reads a line and treat it as the end of input.
   2. Let it end the verb through the handler.
   Recommendation: 1, in a shared reader, so the two confirmations stop differing.
5. **Extra options the design does not list**: `questions --project|--plan`, `answer -i` and `--action answer|withdraw|later`, `recipe run --source`, `enrol-harness --no-input`. Recommendation: list the ones that stay in `01-commands.adoc` and remove `-i` and `--source`.

## g04-context-refusals

1. **The operator checks name the variable, the specification asks for the harness.**
   `02-operator-channel.adoc:156` says "a diagnostic naming the detected harness"; `OperatorGate.java:84-90` passes
   only `marker` (the variable), and the texts say "({marker} is set)". Proposals: (1) change the specification to
   "naming the marker that was set", which is what the operator can act on; (2) add the harness to the texts;
   (3) both, harness and marker. Recommendation: 1.
2. **Where does the version probe of `enrol-harness` run?** The specification says "as a probe job"
   (`02-operator-channel.adoc:164`); the client runs it itself (finding 7). Proposals: (1) the runtime runs it and
   the client only shows the result; (2) the specification states that the terminal client probes with a reduced
   environment and the runtime re-checks; (3) leave it and record the deviation in the implementation watch.
   Recommendation: 1, since the login `PATH` already travels in the request (`01-cli-and-installer.adoc:189`).
3. **Secrets of a verb run as one shell command.** `02-operator-channel.adoc:16` names
   `System.console().readPassword()` for a shell command and the character-wise read for the console;
   `CredentialsCommand.java:296` uses `SecretReader` for both, and `04-console.adoc:323` describes only that one.
   Proposals: (1) the specification names the one reader for both; (2) the shell verb goes back to `readPassword`.
   Recommendation: 1.
4. **A state directory with another mode.** The specification states the modes (`01-cli-and-installer.adoc:177`)
   and is silent on a directory that already exists with another one. Today it is refused and the history is
   dropped without a word. Proposals: (1) say so once when the console opens; (2) repair the mode when the
   directory is the user's own and no link; (3) keep it silent. Recommendation: 1.
5. **A refused read of the projects is "no project".** `StartApi.projects()` returns an empty list for every status
   but 200 (`StartApi.java:128-135`, stated in its comment). Is a start that then says no project is enrolled the
   wanted answer to a `500`, or should the refusal be shown? Recommendation: show the refusal; keep the empty list
   for `404` only.

## g05-console-jline

1. **How an `answer` line reaches the history** (g05-1). The specification says "recorded without the option it chose"; the design says answers are never written. Proposals: (1) record `answer <id>` only, every option and positional behind the id dropped; (2) do not record `answer` lines at all; (3) record the line and change the specification. Recommendation: 1, it is what the specification says and keeps ↑ useful.
2. **`@Nullable` returns** (g05-21). The loaded skill forbids them; `CLAUDE.md` only asks for `@NullMarked`, and the module uses `@Nullable` returns everywhere. Proposals: (1) the skill holds: `Optional` for new and touched code; (2) `CLAUDE.md` says that `@Nullable` returns are allowed in this repository. Recommendation: 2, stated once, unless the operator wants the migration.
3. **`bundle_drift`** (g05-18). Proposals: (1) add the kind to `pm-api` with its badge text and command; (2) mark the row in `04-console.adoc` as an open item until the runtime serves it. Recommendation: 2 until a runtime serves the kind.
4. **A history file that fails the check** (g05-2). Proposals: (1) no history file for the session and one line that says why; (2) refuse to open the console. Recommendation: 1.
5. **`web qr` without an open code.** The design says "the QR code of the open pairing code again"; the code shows a QR code of the bare URL. Proposals: (1) keep; (2) say that no code is open and name `web pair`. Recommendation: 2, the bare URL pairs nothing.

## g06-root-dialogues

1. `epic next` over a full scope: the design says `over_scope`, `--over-scope|--no-over-scope`, scope unchanged; `pm-api` (`PlanActionRequest.java:43`) and the client say `raise_scope`, `--raise-scope|--no-raise`, scope plus one. (a) The design is the target and contract and client follow; (b) the contract is the target and `19-actions.adoc`, `01-commands.adoc:77` and `shared/work-actions.adoc:224` are corrected. Recommendation: (a), the shared design states the intent ("leaves the scope as it is").
2. The consent `Connect the web app?` after an onboarding completed in the terminal (`EntryFlow.java:321-322`, `operator.entry.web_consent`) is in no design file; `05-transcripts-entry.adoc:246` says the entry "goes on as for a ready machine from `entry.pairing`". (a) Add the consent to the design; (b) remove it. Recommendation: (a), opening a browser after a terminal onboarding without asking is the larger surprise.
3. `PM_PROJECT` (`StartDialogue.java:1340`) is named in no document. (a) Remove it with finding 1; (b) document it as an addressing rule. Recommendation: (a).
4. Readers that accept several wire shapes (`EntryFlow.isMachineOnboarded` three, `getCompletedOnboardStep` two, `ProjectSelector.parsePlans` `id`/`plan_id` and list or `{plans:[]}`; `DecisionBlockWords` "a legacy payload"): are these the shapes of today's runtime and the mock, or shims that "Pre-1.0: no … backward-compatibility shims" (CLAUDE.md) forbids? Recommendation: keep one shape per reader and fix the mock scenario that needs another.
5. `@Nullable` on return types is used throughout these files (`DecisionAddress.openDecisions`, `ProjectSelector.matchWorkingDirectory`, most private helpers); the java-null-safety skill says "Never use `@Nullable` [for return types] — use `Optional<T>`", CLAUDE.md does not. Is the skill's rule binding here? Recommendation: bind it for public and package-visible methods only, and leave private helpers.
6. Hold acts that end work ask the consent first and the reason after it (`HoldDialogue.java:366-382`), and `abort` uses the generic `operator.actions.hold.confirm`; `19-actions.adoc:368` says "_abort the plan_ is the dialogue `Abort fix-relay?` of `plan cancel`". Recommendation: route `abort` and `end_plan` through the one end dialogue of `WorkActionDialogue.end`.

## g07-dialogue-actions-layout

1. **`--no-input` at a server state** (g07-5). The design passes server states and stops at the first unanswered choice; the code and a test stop at the server state. (1) The client waits for a server state under `--no-input`, without a terminal, and the design stays. (2) The design says that a run under `--no-input` ends at a server state the runtime does not finish within the request. Recommendation: 1; a script cannot do anything with exit 3 at a state that asks nothing.
2. **Typed-ahead input** (g07-7). The code keeps what was typed during a wait for the next prompt, on purpose. (1) Drop it when the state changes, as the design says for a state changed by another channel. (2) Keep it and say so in the design. Recommendation: 1; an `Enter` typed during a scan otherwise takes the proposal of a state nobody read.
3. **The acts of an epic's hold** (g07-4). `WorkActions` carries only `hold_kind` for an epic. (1) The client reads the epic's hold record as it does for a plan. (2) The contract gains the acts in `WorkActions`. (3) The table stays and the design names it as the client's. Recommendation: 1 or 2, whichever the runtime serves; 3 contradicts the principle.
4. **The leave key** (g07-14): is `q`/`v` meant to be a catalogue key (`operator.key.leave`) like the others, so the collision test covers it? Recommendation: yes.
5. **The flat link form** (g07-9): is a body without the `operator` envelope still served anywhere? If not, the branch and its "last link is primary" rule can go.

## g08-tui

1. `Ctrl+Z` has two paths and JLine feeds both (finding 1). Which one stays?
   1. The loop handles the byte; the `TSTP` handler only sets a flag the loop reads (keeps "one thread draws", also for an external `SIGTSTP`).
   2. Only the handler suspends; the loop drops the byte `0x1a`.
   3. Set `org.jline.terminal.softwareSignals=false` and keep both.
   Recommendation: 1.
2. An unbound escape sequence (finding 2): swallow it whole in the loop as the filter bar does, or bind a catch-all for `ESC [` and `ESC O` to `IGNORE`? Recommendation: swallow it whole in one place, used by the levels, the menu and the filter.
3. A malformed `machine-config.json` makes `fullScreenConfigured` return `true` without a word (`TuiScreenDriver.java:283-298`); the design (`15-overview.adoc:669`) is silent. Keep it silent, or name the unreadable file once? Recommendation: keep the default, and say it where the other configuration errors are said.
4. An open view on a terminal resized below 60 x 20: stay and draw what fits (today), or leave with the reason line? The design names the minimum for opening only (`15-overview.adoc:509-515`).
5. `@Nullable` return types (finding 11): does the module follow the skill's rule, or is `@Nullable` on returns its convention? If the latter, the finding falls.

## g09-overview-app

1. The header's longest wait (`!2 2 h 30 min`) is in every design sample and in no code. Proposals: (1) build it (the app
   passes the oldest `since` of the needs page, the frame draws it); (2) take it out of the design. Recommendation: 1,
   together with the paging of finding 1, because the oldest item may be on a later page.
2. Reads on the key thread run under the application monitor and before the next frame (`openProject`, `openReports`,
   `openSystem`, `r`), and a whole dialogue runs under it too (`runDialogue` inside `handleLocked`). The design says only
   "One thread draws" (`15-overview.adoc:668`) and nothing about a read that takes long. Proposals: (1) leave it, the
   runtime is local; (2) state a bound for a read on a key and what the frame shows meanwhile. Recommendation: 2 as a
   design line; the changes level already documents why its file read runs outside the monitor (`:4003-4008`).
3. `pm-dev-java:java-null-safety` says "Never use `@Nullable` for return types"; the class has about forty private or
   package-private `@Nullable` returns. Proposals: (1) the rule holds for public API only and the project says so;
   (2) convert. Recommendation: 1; the rule's own reasons are about API boundaries.
4. `p` in the system level: one project (code) or the lines once per project (`shared/system.adoc:90`)? Proposals:
   (1) design follows the code and names which project; (2) code follows the design. Recommendation: decide with the web
   app's form, which the shared design describes.
5. On a structural event the overview root reads `/api/v1/projects`, the reports, the needs and two requests per
   project (`fetchOverviewExtras`), and `activity.changed` and `tokens.changed` are structural (`:153-157`). Is a summary
   endpoint for the three bands intended, so that the client stops computing the bands from 2·N reads? No rule is
   broken today.

## g10-levels

1. **May a live read reopen a node the operator folded?** The design says `Space` folds and that what was opened stays
   open; it does not say what a read does to a fold. (1) A fold stays until the operator opens it or the position moves
   into another node; (2) the current position is always open, a fold of it lasts until the next event; (3) as 1, and
   `.` opens the position again. Recommendation: 1 with 3, since `.` already exists for "show me where it is"
   (`16-plan-view.adoc:57`).
2. **What is "most used" in the explorer?** `17-projects.adoc:113-114` says "by name or by most used"; the code orders
   by the last activity. (1) Rename the order to "most recent"; (2) the runtime serves a use count or the order itself;
   (3) leave it. Recommendation: 2 if `shared/project-explorer.adoc` means frequency, else 1; the client should not
   sort what the runtime orders.
3. **Does the skill's rule "never `@Nullable` on a return type" hold in `pm-operator`?** `CLAUDE.md` asks for
   `@NullMarked` only; the levels return `@Nullable` about 55 times. (1) The rule holds, a plan converts the models to
   `Optional`; (2) the rule holds for public methods only; (3) the project waives it for view models and says so in
   `CLAUDE.md`. Recommendation: 3 or 2: the row-id lookups (`projectOf`, `reportIdOf`, `open`) are called in key handlers
   where `Optional` adds nothing, but an unwritten waiver will be found again by every review.
4. **Where does a landing's analysis come from?** The epic view parses it out of an event's text (finding 15).
   (1) The epic resource serves landings with their analysis; (2) the line is dropped from the level until it does.
   Recommendation: 2 now, 1 with the contract.

## x1-picocli-tree

1. **Where do the help texts come from?** The design is silent on the mechanism; the code has literals plus a partial
   bundle (x1-picocli-tree-1). Proposals: (1) every command, option and parameter gets a catalogue key and the literal
   goes; (2) the literal stays as the English text and only `de` keys are added; (3) help stays English by decision and
   the design says so. Recommendation: 1, because the completer already shows these texts inside the console.
2. **What is a contradiction of two flags: usage (2) or refusal (1)?** The design's table names "an unknown verb,
   option, or option value" for 2 and fixes 1 only for `--watch` with `--json`. Proposals: (1) every excluded pair is
   a usage error, exit 2, one catalogue text; (2) keep both, and the design lists which pair is which. Recommendation: 1.
3. **`-h` on sub-commands.** The root has `-h`, `--help`, `-V`, `--version`; the verbs have `--help` only.
   Proposals: (1) `-h` on every verb; (2) the design says `--help` only. Recommendation: 1; no verb uses `-h` for
   anything else.
4. **`@OperatorVerb`.** Proposals: (1) remove it; (2) make it the source of `OperatorActs` and put it on acts only, so
   the name sets go. Recommendation: 2 only if a verb with a read and an acting form (`sweep`, `plan settings`,
   `runtime upgrade`, `web devices`, `catalogue`) can be expressed; otherwise 1.
5. **The names of `epic next`'s flags.** The code says `--raise-scope|--no-raise`, the design
   `--over-scope|--no-over-scope`. Which is the agreed pair?
6. **Is the command model built too often?** One shell verb builds the 104-command model two or three times (probe,
   `readLine` when a project or plan is named, the run), one console line up to five times (`helpAskedFor`,
   `readLine`, then `execute`). The design names no budget for a verb of `pm-operator`; `PM-TECH-3` is cited for the
   relay. Nothing measured here.

## x2-tests

1. x2-tests-10: is a command test that passes a fixed id such as `my-service` to the verb "input data" in the sense
   of `CLAUDE.md`, when the same literal is in the fake runtime's answer and in the expected output?
   (1) yes, generate it; (2) no, it is the fixture's contract, and the rule is narrowed in `CLAUDE.md`.
   Recommendation: (1) for ids and names, since 173 files already do it.
2. x2-tests-8: should the JVM run of `PmOperatorProcessIT.startupToFirstRequest` report a skip of the budget
   instead of a pass? (1) assume the native image for the assertion and keep the measurement; (2) leave it.
   Recommendation: (1).

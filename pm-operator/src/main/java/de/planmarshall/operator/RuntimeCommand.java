/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.interaction.OperatorText;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.onboarding.MachineSettingsUpdateRequest;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.api.runtime.RuntimeRecord;
import de.planmarshall.api.runtime.RuntimeUnavailableException;
import de.planmarshall.api.system.RuntimeLifecycleState;
import de.planmarshall.api.system.RuntimeStatus;
import de.planmarshall.api.system.SystemSnapshot;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator runtime}: starts, stops, restarts, or upgrades the runtime (01-commands.adoc#commands,
 * 25-system.adoc).
 */
@Command(name = "runtime", description = "Starts, stops, restarts, or upgrades the runtime.",
                    subcommands = {
                                        RuntimeCommand.StartCommand.class,
                                        RuntimeCommand.StopCommand.class,
                                        RuntimeCommand.RestartCommand.class,
                                        RuntimeCommand.UpgradeCommand.class,
                                        RuntimeCommand.InstallCommand.class,
                                        RuntimeCommand.UninstallCommand.class
                    })
public final class RuntimeCommand implements Callable<Integer> {

    private static final String DRAIN = "drain";
    private static final String CHECK_UPDATES = "check_updates";
    private static final String CONSENT_STATE = "runtime.update-consent";
    private static final String PROGRESS_MARK = Glyphs.PROGRESS + " ";
    private static final String PARAM_INSTALLED = "installed";
    private static final String PARAM_VERSION = "version";
    private static final String OPTION_WITHDRAW = "--withdraw";
    private static final String CHECK_MARK = Glyphs.CHECK + " ";

    /** The clock time a line names a moment of today with, as the validity of a pairing code is named. */
    private static final DateTimeFormatter CLOCK_TIME = DateTimeFormatter.ofPattern("HH:mm");

    /** The step in which an upgrade waits for what runs: the links are switched, so it cannot be withdrawn. */
    private static final String STEP_DRAINING = "draining";

    /** The catalogue's word for a value the runtime did not name. */
    private static final String KEY_UNKNOWN = "common.unknown";

    /** The places of the check list an upgrade has behind it when it waits, in the words of {@code system.upgrade.step}. */
    private static final List<String> PLACES_BEFORE_THE_WAIT = List.of("fetch", "verify", "install");

    /** The operator's stop of the runtime (its drain request included), and the withdrawal of its drain. */
    private static final String OPERATOR_STOP = "/api/v1/operator/runtime/stop";

    /** The line of a withdrawal refused because a signal started the drain. */
    private static final String SIGNAL_DRAIN = "operator.system.signal_drain";

    /** The line of a withdrawal refused because the runtime has begun to stop. */
    private static final String TOO_LATE = "system.stopping.too_late";

    @Spec
    CommandSpec spec = CommandSpec.create();

    RuntimeCommand(OperatorContext context) {
        Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() {
        // A group verb without its sub-verb is a usage error: the usage on stderr, exit code 2.
        return Usage.missingSubcommand(spec);
    }

    /**
     * When a stop, a restart or an upgrade takes place: one declaration for the three verbs
     * ({@code 25-system.adoc}). {@code --drain} is the alias of {@code --when-done} a script can
     * type.
     */
    static final class Timing {

        @Option(names = "--drain", descriptionKey = "operator.runtime.option.drain",
                            description = "When what runs is done: the alias of --when-done.")
        boolean drain;

        @Option(names = "--when-done", descriptionKey = "operator.runtime.option.when_done",
                            description = "When what runs is done; answers the confirmation.")
        boolean whenDone;

        @Option(names = "--now", descriptionKey = "operator.runtime.option.now", description = "Now; answers the confirmation.")
        boolean now;

        /** @return whether the line names a time at all */
        boolean given() {
            return drain || whenDone || now;
        }

        /** @return the choice of when the options answered, or {@code null} for the dialogue */
        RuntimeActDialogue.@Nullable When when() {
            if (drain || whenDone) {
                return RuntimeActDialogue.When.WHEN_DONE;
            }
            return now ? RuntimeActDialogue.When.NOW : null;
        }

        /**
         * Refuses {@code --now} beside the drain when the line is read.
         *
         * @param spec    the command specification of the verb
         * @param context the operator context
         * @throws CommandLine.ParameterException when the options contradict each other
         */
        void requireOne(CommandSpec spec, OperatorContext context) {
            if (now && (drain || whenDone)) {
                throw usage(spec, context, "operator.system.timing_conflict", Map.of());
            }
        }

        /**
         * Refuses a time beside a form of the verb that takes none.
         *
         * @param spec    the command specification of the verb
         * @param context the operator context
         * @param option  the option of that form
         * @throws CommandLine.ParameterException when the line names a time
         */
        void requireNone(CommandSpec spec, OperatorContext context, String option) {
            if (given()) {
                throw usage(spec, context, "operator.system.no_timing", Map.of("option", option));
            }
        }
    }

    /**
     * @return the refusal of a line the verb can refuse when it reads it: usage, exit code {@code 2}
     */
    private static CommandLine.ParameterException usage(CommandSpec spec, OperatorContext context, String key,
                        Map<String, Object> params) {
        return Usage.refuse(spec, context.clientEnvironment().locale(), key, params);
    }

    /**
     * @param now whether the act runs now
     * @return the body that names the choice of when
     */
    private static Map<String, Object> whenBody(boolean now) {
        var body = new LinkedHashMap<String, Object>();
        body.put("when", now ? "now" : DRAIN);
        if (!now) {
            body.put(DRAIN, true);
        }
        if (now) {
            body.put("now", true);
        }
        return body;
    }

    @Command(name = "start", description = "Starts the runtime unless one runs. Runs without operator checks.")
    static final class StartCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        StartCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            var out = spec.commandLine().getOut();
            var locale = context.clientEnvironment().locale();
            var recorded = RuntimeRecord.read(context.paths().runtimeRecord());
            var ranAlready = recorded.isPresent() && recorded.get().processAlive();
            if (!ranAlready) {
                out.println(MessageCatalogue.format(locale, "operator.system.starting", Map.of()));
                out.flush();
            }
            var runtime = context.runtime(true);
            var status = StatusCommand.fetch(runtime);
            out.println(OperatorStyle.of(context).paint(Style.Role.DONE,
                                CHECK_MARK + runningLine(locale, status, ranAlready, runtime)));
            out.flush();
            return 0;
        }

        /**
         * @return the sentence that says which runtime runs and since when: {@code already running}
         *         where one ran before the verb, and with the plans that run again where the verb
         *         started it and they can be read; without the moment where the status names none
         */
        private String runningLine(String locale, Map<String, Object> status, boolean ranAlready,
                            RuntimeClient runtime) {
            var version = TerminalSanitizer.sanitizeLine(String.valueOf(status.getOrDefault(PARAM_VERSION,
                                MessageCatalogue.format(locale, KEY_UNKNOWN, Map.of()))));
            // The status names the moment as the system view reads it, or as the overview does.
            var startedAt = status.get("started_at");
            var since = since(locale, startedAt != null ? startedAt : status.get("running_since"));
            if (since == null) {
                return MessageCatalogue.format(locale, "operator.system.running_untimed",
                                    Map.of(PARAM_VERSION, version));
            }
            var plans = ranAlready ? null : runningPlans(runtime);
            if (plans == null) {
                return MessageCatalogue.format(locale, ranAlready ? "operator.system.already_running"
                                    : "operator.system.running_since", Map.of(PARAM_VERSION, version, "time", since));
            }
            return MessageCatalogue.format(locale, "operator.system.started",
                                Map.of(PARAM_VERSION, version, "time", since, "plans", plans));
        }

        /**
         * @return the moment the runtime runs since: its clock time where that is today, and with its
         *         day, as the views name a moment, where it is an earlier day; {@code null} where the
         *         status names none this client can read
         */
        private @Nullable String since(String locale, @Nullable Object startedAt) {
            if (startedAt == null) {
                return null;
            }
            try {
                var clock = context.clock();
                var moment = Instant.parse(startedAt.toString());
                var zone = clock.getZone();
                if (LocalDate.ofInstant(moment, zone).equals(LocalDate.now(clock))) {
                    return LocalTime.ofInstant(moment, zone).format(CLOCK_TIME);
                }
                return OverviewFormatting.formatEndedTime(locale, moment, clock);
            } catch (DateTimeParseException _) {
                return null;
            }
        }

        /** @return the plans the snapshot counts as running, or {@code null} where it cannot be read */
        private static @Nullable Integer runningPlans(RuntimeClient runtime) {
            try {
                var response = runtime.send(HttpRequest.get("/api/v1/system"));
                if (response.status() != 200) {
                    return null;
                }
                var running = SystemSnapshot.fromJson(response.bodyText()).work().plansByState().get("running");
                return running != null ? running : 0;
            } catch (IOException _) {
                // A snapshot this client cannot read counts nothing: the line names no plans.
                return null;
            }
        }
    }

    @Command(name = "stop", description = "Asks the runtime to stop.")
    @OperatorVerb
    static final class StopCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Mixin
        Timing timing = new Timing();

        @Option(names = "--no-input", descriptionKey = HelpTexts.NO_INPUT_KEY, description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = OPTION_WITHDRAW, descriptionKey = "operator.runtime.option.withdraw_stop",
                            description = "Withdraw a requested drain")
        boolean withdraw;

        StopCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            if (withdraw) {
                timing.requireNone(spec, context, OPTION_WITHDRAW);
            }
            timing.requireOne(spec, context);
            context.gate().verify();
            var out = spec.commandLine().getOut();
            try {
                if (withdraw) {
                    return withdraw(out);
                }

                var answer = RuntimeActDialogue.confirm(context, out, spec.commandLine().getErr(),
                                    RuntimeActDialogue.Act.STOP, timing.when(), noInput, null);
                if (answer.when() == null) {
                    return answer.exitCode();
                }
                var stopNow = answer.when() == RuntimeActDialogue.When.NOW;

                var body = whenBody(stopNow);
                body.put("then", "exit");

                var response = context.runtime(false).send(
                                    HttpRequest.json("POST", OPERATOR_STOP, JsonTree.write(body)));
                if (response.status() != 202 && response.status() != 200) {
                    throw new OperatorRefusedException("runtime stop", response);
                }
                printProgress(out, stopNow);
            } catch (RuntimeUnavailableException _) {
                var refusal = RuntimeActDialogue.notStopped(context);
                RuntimeActDialogue.print(context, out, spec.commandLine().getErr(), refusal);
                return refusal.exitCode();
            }
            out.flush();
            return 0;
        }

        /**
         * Says what the runtime does now and which ways on still apply ({@code 25-system.adoc#t-stop}).
         * After a stop now there is none: it is the act just done, and a withdrawal is refused once
         * the runtime has begun to stop, so the line says how to start it again. A drain offers the
         * stop now while the runtime drains, and the withdrawal while the runtime says that the
         * drain can be withdrawn; where the status cannot be read neither is offered, because
         * nothing says that one applies: the runtime may have stopped already.
         */
        private void printProgress(PrintWriter out, boolean stopNow) {
            var locale = context.clientEnvironment().locale();
            var style = OperatorStyle.of(context);
            if (stopNow) {
                out.println(style.paint(Style.Role.RUNNING,
                                    PROGRESS_MARK + MessageCatalogue.get(locale, "operator.runtime.stopping_now")));
                out.flush();
                return;
            }
            var status = readRuntimeStatus(context);
            var line = stoppingLine(locale, status);
            out.println(style.paint(Style.Role.RUNNING, PROGRESS_MARK
                                + (line != null ? line : MessageCatalogue.get(locale, "operator.runtime.stopping_when_done"))));
            var draining = status != null && status.state() == RuntimeLifecycleState.DRAINING;
            if (draining) {
                printWay(context, out, "stop_now", Map.of());
            }
            if (draining && status.drainWithdrawable()) {
                printWay(context, out, "stop_withdraw", Map.of());
            }
            out.flush();
        }

        /**
         * Withdraws a drain the operator asked ({@code DELETE /api/v1/operator/runtime/stop},
         * runtime-lifecycle/01-startup-recovery-drain.adoc#withdraw-drain). The runtime refuses
         * {@code not_withdrawable} for a drain of a signal and once it has begun to stop; each
         * refusal prints its line of 25-system.adoc#t-stop and exits {@code 1}, and every other
         * refusal is the runtime's refusal of the act.
         */
        private int withdraw(PrintWriter out) throws IOException {
            var response = context.runtime(false).send(HttpRequest.delete(OPERATOR_STOP));
            var locale = context.clientEnvironment().locale();
            var style = OperatorStyle.of(context);
            if (response.status() == 200 || response.status() == 204) {
                out.println(OperatorStyle.done(
                                    MessageCatalogue.format(locale, "system.stopping.withdrawn", Map.of()), style));
                out.flush();
                return 0;
            }
            var refusal = withdrawRefusal(response);
            if (refusal == null) {
                throw new OperatorRefusedException("runtime stop --withdraw", response);
            }
            var err = spec.commandLine().getErr();
            err.println(style.paint(Style.Role.DANGER,
                                OperatorStyle.refused(MessageCatalogue.format(locale, refusal, Map.of()))));
            err.flush();
            return PmOperator.EXIT_FAILURE;
        }
    }

    /**
     * @param response the runtime's answer to a withdrawal
     * @return the key of the line a {@code not_withdrawable} refusal prints, or {@code null} for
     *         every other answer
     */
    static @Nullable String withdrawRefusal(HttpResponse response) {
        if (response.body().length == 0) {
            return null;
        }
        final Map<String, Object> body;
        try {
            body = JsonTree.asObject(JsonTree.parse(response.body()));
        } catch (IOException _) {
            return null;
        }
        if (body == null || ApiErrorCode.fromWireOrNull(JsonTree.string(body, "error")) != ApiErrorCode.NOT_WITHDRAWABLE) {
            return null;
        }
        var detail = JsonTree.string(JsonTree.object(body, "detail"), OperatorText.FIELD_KEY);
        return SIGNAL_DRAIN.equals(detail) ? SIGNAL_DRAIN : TOO_LATE;
    }

    @Command(name = "restart", description = "Restarts the runtime.")
    @OperatorVerb
    static final class RestartCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Mixin
        Timing timing = new Timing();

        @Option(names = "--no-input", descriptionKey = HelpTexts.NO_INPUT_KEY, description = HelpTexts.NO_INPUT)
        boolean noInput;

        RestartCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            timing.requireOne(spec, context);
            context.gate().verify();
            var out = spec.commandLine().getOut();
            var answer = RuntimeActDialogue.confirm(context, out, spec.commandLine().getErr(),
                                RuntimeActDialogue.Act.RESTART, timing.when(), noInput, null);
            if (answer.when() == null) {
                return answer.exitCode();
            }
            var restartNow = answer.when() == RuntimeActDialogue.When.NOW;

            var body = whenBody(restartNow);
            body.put("then", "restart");

            var response = context.runtime(true).send(
                                HttpRequest.json("POST", OPERATOR_STOP, JsonTree.write(body)));
            if (response.status() == 200 || response.status() == 202) {
                printProgress(out, restartNow);
                return 0;
            }
            throw new OperatorRefusedException("runtime restart", response);
        }

        private void printProgress(PrintWriter out, boolean restartNow) {
            var locale = context.clientEnvironment().locale();
            var style = OperatorStyle.of(context);
            var status = readRuntimeStatus(context);
            var line = stoppingLine(locale, status);
            var shown = line != null ? line : MessageCatalogue.get(locale, "system.restart.running");
            out.println(style.paint(Style.Role.RUNNING, PROGRESS_MARK + shown));
            // The restart now is offered only to shorten a wait: after a restart now it is the act just
            // done, and only a runtime that drains waits. Where the status cannot be read, or says that
            // the runtime runs again, the same command would start another restart.
            if (!restartNow && status != null && status.state() == RuntimeLifecycleState.DRAINING) {
                printWay(context, out, "restart_now", Map.of());
            }
            out.flush();
        }
    }

    @Command(name = "upgrade", description = "Checks, checks out notes, or upgrades runtime version.")
    @OperatorVerb
    static final class UpgradeCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", arity = "0..1", descriptionKey = "operator.runtime.option.version",
                            description = "Version to upgrade to")
        @Nullable
        String version;

        @Option(names = "--check", descriptionKey = "operator.runtime.option.check", description = "Check for newer version")
        boolean check;

        @Option(names = "--notes", descriptionKey = "operator.runtime.option.notes",
                            description = "Display release notes for newer version")
        boolean notes;

        @Option(names = OPTION_WITHDRAW, descriptionKey = "operator.runtime.option.withdraw_upgrade",
                            description = "Withdraw upgrade request")
        boolean withdraw;

        @Mixin
        Timing timing = new Timing();

        @Option(names = "--no-input", descriptionKey = HelpTexts.NO_INPUT_KEY, description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--consent", descriptionKey = "operator.runtime.option.consent",
                            description = "Consent for this run only: the kind the stopped run names, such as check_updates")
        @Nullable
        List<String> consent;

        UpgradeCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            requireOneForm();
            var out = spec.commandLine().getOut();
            if (notes) {
                return showNotes(out);
            }
            if (check) {
                return runCheck(out);
            }
            context.gate().verify();
            if (withdraw) {
                return withdrawUpgrade(out);
            }
            return executeUpgrade(out);
        }

        /**
         * Refuses, when the line is read, the forms the design writes as lines of their own and a
         * line combines: more than one of {@code --check}, {@code --withdraw} and {@code --notes},
         * a version beside {@code --check} or {@code --withdraw} (the notes take one), and a time
         * beside any of the three.
         */
        private void requireOneForm() {
            var forms = new ArrayList<String>();
            if (check) {
                forms.add("--check");
            }
            if (withdraw) {
                forms.add(OPTION_WITHDRAW);
            }
            if (notes) {
                forms.add("--notes");
            }
            if (forms.size() > 1 || (version != null && (check || withdraw))) {
                throw usage(spec, context, "operator.system.one_form", Map.of());
            }
            if (!forms.isEmpty()) {
                timing.requireNone(spec, context, forms.getFirst());
            }
            if (consent != null && !check) {
                throw usage(spec, context, "operator.runtime.consent_check_only", Map.of());
            }
            timing.requireOne(spec, context);
        }

        private int showNotes(PrintWriter out) throws IOException {
            var encoded = version != null ? OperatorUrlUtil.encodeQueryValue(version) : null;
            var url = "/api/v1/system/release-notes" + (encoded != null ? "?version=" + encoded : "");
            // Outside the closed list of verbs that work without a runtime: started on demand.
            var response = context.runtime(true).send(HttpRequest.get(url));
            if (response.status() != 200) {
                throw new OperatorRefusedException("runtime upgrade --notes", response);
            }
            for (var line : response.bodyText().split("\\R", -1)) {
                out.println(TerminalSanitizer.sanitizeLine(line));
            }
            out.flush();
            return 0;
        }

        private int runCheck(PrintWriter out) throws IOException {
            var locale = context.clientEnvironment().locale();
            var consentAnswer = checkConsent(out, locale);
            if (consentAnswer != null) {
                return consentAnswer;
            }
            var response = context.runtime(true).send(
                                HttpRequest.json("POST", "/api/v1/operator/runtime/upgrade/check", "{}"));
            if (response.status() != 200) {
                throw new OperatorRefusedException("runtime upgrade --check", response);
            }
            var body = JsonTree.asObject(JsonTree.parse(response.bodyText()));
            var found = body != null ? JsonTree.string(body, PARAM_VERSION) : null;
            var available = body != null && body.get("available") instanceof Boolean value ? value : null;
            var releaseDate = body != null ? JsonTree.string(body, "release_date") : null;
            var date = releaseDate != null ? releaseDate : "";
            var installed = installedOrUnknown(locale);
            final String line;
            if (Boolean.TRUE.equals(available) && found != null) {
                line = CommandWords.here(context, MessageCatalogue.format(locale, "operator.runtime.upgrade.check_available",
                                    Map.of(PARAM_VERSION, TerminalSanitizer.sanitizeLine(found),
                                                        "date", TerminalSanitizer.sanitizeLine(date),
                                                        PARAM_INSTALLED, installed)));
            } else if (Boolean.FALSE.equals(available)) {
                line = MessageCatalogue.format(locale, "operator.runtime.upgrade.check_current",
                                    Map.of(PARAM_INSTALLED, installed));
            } else {
                line = MessageCatalogue.get(locale, "operator.runtime.upgrade.check_completed");
            }
            out.println(OperatorStyle.of(context).paint(Style.Role.DONE, line));
            out.flush();
            return 0;
        }

        /**
         * Asks the {@code check_updates} consent where it is not remembered and no option answered
         * it for this run.
         *
         * @param out    the verb's output
         * @param locale the interface locale
         * @return {@code null} to go on with the check, or the exit code of a run that stopped
         */
        private @Nullable Integer checkConsent(PrintWriter out, String locale) throws IOException {
            var remembered = isConsentRemembered();
            if (remembered) {
                out.println(OperatorStyle.of(context).paint(Style.Role.DONE,
                                    Glyphs.CHECK + " " + MessageCatalogue.format(locale, "common.consent.remembered",
                                                        Map.of("action", MessageCatalogue.format(locale,
                                                                            "common.consent.kind.check_updates", Map.of())))));
                out.flush();
                return null;
            }
            if (consent != null && consent.contains(CHECK_UPDATES)) {
                return null;
            }
            var prompt = new StartPrompt(context, out, spec.commandLine().getErr(), locale, noInput);
            var choice = new ChoicePrompt(prompt, CONSENT_STATE);
            choice.title(String.join("\n", MessageCatalogue.format(locale, "operator.runtime.update-consent", Map.of()),
                                MessageCatalogue.format(locale, "operator.runtime.update_consent.asks",
                                                    Map.of("platform", platform())),
                                MessageCatalogue.format(locale, "operator.runtime.update_consent.never", Map.of()),
                                MessageCatalogue.format(locale, "operator.runtime.update_consent.tokens", Map.of())));
            try {
                var answer = choice.askRememberableConsent();
                if (answer == ChoicePrompt.ConsentChoice.NO) {
                    out.println(MessageCatalogue.format(locale, "common.consent.nothing_done", Map.of()));
                    out.flush();
                    return 0;
                }
                if (answer == ChoicePrompt.ConsentChoice.REMEMBER) {
                    rememberConsent();
                }
                return null;
            } catch (StartPrompt.MissingInputException _) {
                out.println(MessageCatalogue.format(locale, "operator.common.needs_choice",
                                    Map.of("option", "--consent " + CHECK_UPDATES)));
                out.flush();
                return StartDialogue.EXIT_MISSING_INPUT;
            }
        }

        /** @return the platform a release is looked for, as the releases name it ({@code linux-x86_64}) */
        private static String platform() {
            var system = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            var architecture = System.getProperty("os.arch", "");
            var os = system.startsWith("mac") ? "macos" : system.replaceAll("\\s.*", "");
            return os + "-" + switch (architecture) {
                case "amd64" -> "x86_64";
                case "aarch64" -> "arm64";
                default -> architecture;
            };
        }

        private void rememberConsent() throws IOException {
            context.gate().verify();
            var revision = 0;
            try {
                var settings = new ConfigCommand(context).readSettingsQuiet();
                if (settings != null) {
                    revision = settings.revision();
                }
            } catch (OperatorRefusedException _) {
                // The update still records the choice best-effort against revision zero.
            }
            var body = new MachineSettingsUpdateRequest("consent:" + CHECK_UPDATES, "true", revision).toJson();
            var response = context.runtime(true).send(
                                HttpRequest.json("PUT", ConfigCommand.MACHINE_SETTINGS_PATH, body));
            if (response.status() != 200 && response.status() != 204) {
                throw new OperatorRefusedException("runtime upgrade --check", response);
            }
        }

        private boolean isConsentRemembered() throws IOException {
            try {
                var settings = new ConfigCommand(context).readSettingsQuiet();
                return settings != null && settings.consents().stream()
                                    .anyMatch(c -> c.knownKind() == ConsentKind.CHECK_UPDATES);
            } catch (OperatorRefusedException _) {
                return false;
            }
        }

        private String installedVersion() {
            try {
                var status = StatusCommand.fetch(context.runtime(true));
                var versionValue = status.get(PARAM_VERSION);
                return versionValue != null ? TerminalSanitizer.sanitizeLine(String.valueOf(versionValue)) : "";
            } catch (IOException | IllegalArgumentException _) {
                return "";
            }
        }

        private int withdrawUpgrade(PrintWriter out) throws IOException {
            // Outside the closed list of verbs that work without a runtime: started on demand.
            var response = context.runtime(true).send(HttpRequest.delete("/api/v1/operator/runtime/upgrade"));
            var locale = context.clientEnvironment().locale();
            if (response.status() != 200 && response.status() != 204) {
                throw new OperatorRefusedException("runtime upgrade --withdraw", response);
            }
            out.println(OperatorStyle.of(context).paint(Style.Role.DONE, CHECK_MARK
                                + MessageCatalogue.format(locale, "system.upgrade.withdrawn",
                                Map.of(PARAM_INSTALLED, installedOrUnknown(locale)))));
            out.flush();
            return 0;
        }

        private String installedOrUnknown(String locale) {
            var installed = installedVersion();
            return installed.isBlank() ? MessageCatalogue.format(locale, KEY_UNKNOWN, Map.of()) : installed;
        }

        private int executeUpgrade(PrintWriter out) throws IOException {
            var answer = RuntimeActDialogue.confirm(context, out, spec.commandLine().getErr(),
                                RuntimeActDialogue.Act.UPGRADE, timing.when(), noInput, version);
            if (answer.when() == null) {
                return answer.exitCode();
            }
            var upgradeNow = answer.when() == RuntimeActDialogue.When.NOW;

            var body = whenBody(upgradeNow);
            var target = answer.target() != null ? answer.target() : version;
            if (target != null) {
                body.put(PARAM_VERSION, target);
            }

            var response = context.runtime(true).send(
                                HttpRequest.json("POST", "/api/v1/operator/runtime/upgrade", JsonTree.write(body)));
            if (response.status() == 200 || response.status() == 202) {
                printProgress(out, target, upgradeNow);
                return 0;
            }
            throw new OperatorRefusedException("runtime upgrade", response);
        }

        /**
         * Says what the upgrade does now ({@code 25-system.adoc#t-upgrade}): its title, what it has
         * behind it and what it waits for where the status names the step, and the way on that
         * applies: the withdrawal until the links are switched, the upgrade now once it waits for
         * what runs. Without a step both are named, the upgrade now only where it was not asked.
         */
        private void printProgress(PrintWriter out, @Nullable String target, boolean upgradeNow) {
            var locale = context.clientEnvironment().locale();
            var style = OperatorStyle.of(context);
            var status = readRuntimeStatus(context);
            var targetVersion = target;
            if (targetVersion == null && status != null) {
                targetVersion = status.newerVersion();
            }
            final String title;
            if (targetVersion == null || targetVersion.isBlank()) {
                title = MessageCatalogue.get(locale, "operator.runtime.upgrade_progress");
            } else {
                title = MessageCatalogue.format(locale, "system.upgrade.title",
                                    Map.of(PARAM_VERSION, TerminalSanitizer.sanitizeLine(targetVersion)));
            }
            out.println(style.paint(Style.Role.RUNNING, PROGRESS_MARK + title));
            var installed = status != null ? TerminalSanitizer.sanitizeLine(status.version())
                                : MessageCatalogue.format(locale, KEY_UNKNOWN, Map.of());
            var step = status != null ? status.upgradeStep() : null;
            var waits = STEP_DRAINING.equals(step);
            if (waits) {
                printWait(out, locale, style, status, installed);
            }
            if (!upgradeNow && (waits || step == null)) {
                printWay(context, out, "upgrade_now", Map.of());
            }
            // Whether the upgrade can be withdrawn is the runtime's to say, in any step it names.
            var withdrawable = step == null || (!waits && status.upgradeWithdrawable());
            if (withdrawable) {
                printWay(context, out, "upgrade_withdraw", Map.of(PARAM_INSTALLED, installed));
            }
            out.flush();
        }

        /** Prints what an upgrade that waits has behind it, and what it waits for. */
        private static void printWait(PrintWriter out, String locale, Style style, RuntimeStatus status,
                            String installed) {
            var done = PLACES_BEFORE_THE_WAIT.stream()
                                .map(place -> style.paint(Style.Role.DONE, CHECK_MARK + MessageCatalogue.format(locale,
                                                    "system.upgrade.step",
                                                    Map.of("step", place, PARAM_INSTALLED, installed, PARAM_VERSION, ""))))
                                .toList();
            out.println("  " + String.join("   ", done));
            if (status.drainRemainingCount() < 1) {
                // The runtime names no count: the line says that the upgrade waits, and counts nothing.
                out.println("  " + style.paint(Style.Role.RUNNING, PROGRESS_MARK + MessageCatalogue.format(locale,
                                    "system.upgrade.step", Map.of("step", "wait", PARAM_INSTALLED, installed, PARAM_VERSION, ""))));
                return;
            }
            var what = status.drainRemainingItems().isEmpty()
                                ? MessageCatalogue.format(locale, KEY_UNKNOWN, Map.of())
                                : String.join(", ", status.drainRemainingItems().stream()
                                .map(TerminalSanitizer::sanitizeLine).toList());
            out.println("  " + style.paint(Style.Role.RUNNING, PROGRESS_MARK + MessageCatalogue.format(locale,
                                "operator.runtime.upgrade_waiting",
                                Map.of("count", status.drainRemainingCount(), "what", what))));
        }
    }

    @Command(name = "install", description = "Installs the per-user service unit for the runtime.")
    @OperatorVerb
    static final class InstallCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        InstallCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var response = context.runtime(true).send(
                                HttpRequest.json("POST", "/api/v1/operator/runtime/service", "{}"));
            if (response.status() != 200 && response.status() != 201 && response.status() != 202
                                && response.status() != 204) {
                throw new OperatorRefusedException("runtime install", response);
            }
            var out = spec.commandLine().getOut();
            out.println(OperatorStyle.of(context).paint(Style.Role.DONE,
                                MessageCatalogue.get(context.clientEnvironment().locale(),
                                                    "operator.runtime.service_installed")));
            out.flush();
            return 0;
        }
    }

    @Command(name = "uninstall", description = "Removes the per-user service unit of the runtime.")
    @OperatorVerb
    static final class UninstallCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        UninstallCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var response = context.runtime(true).send(
                                HttpRequest.delete("/api/v1/operator/runtime/service"));
            if (response.status() != 200 && response.status() != 202 && response.status() != 204) {
                throw new OperatorRefusedException("runtime uninstall", response);
            }
            var out = spec.commandLine().getOut();
            out.println(OperatorStyle.of(context).paint(Style.Role.DONE,
                                MessageCatalogue.get(context.clientEnvironment().locale(),
                                                    "operator.runtime.service_uninstalled")));
            out.flush();
            return 0;
        }
    }

    /**
     * Prints one way on with what it does, as it is typed where the operator is.
     *
     * @param name the name of the way below {@code operator.runtime.way.}
     */
    private static void printWay(OperatorContext context, PrintWriter out, String name, Map<String, Object> params) {
        var all = new LinkedHashMap<>(params);
        out.println(CommandWords.here(context,
                            MessageCatalogue.format(context.clientEnvironment().locale(), "operator.runtime.way." + name, all)));
    }

    private static @Nullable RuntimeStatus readRuntimeStatus(OperatorContext context) {
        try {
            var response = context.runtime(false).send(HttpRequest.get("/api/v1/status"));
            if (response.status() == 200) {
                return RuntimeStatus.fromJson(response.bodyText());
            }
        } catch (IOException | IllegalArgumentException _) {
            // no status available; the verb falls back to its own line
        }
        return null;
    }

    private static @Nullable String stoppingLine(String locale, @Nullable RuntimeStatus status) {
        if (status == null) {
            return null;
        }
        if ((status.state() == RuntimeLifecycleState.DRAINING
                            || status.state() == RuntimeLifecycleState.STOPPING)
                            && status.drainRemainingCount() > 0) {
            var what = status.drainRemainingItems().isEmpty()
                                ? MessageCatalogue.format(locale, KEY_UNKNOWN, Map.of())
                                : String.join(", ", status.drainRemainingItems().stream()
                                .map(TerminalSanitizer::sanitizeLine).toList());
            return MessageCatalogue.format(locale, "system.stopping.line",
                                Map.of("count", status.drainRemainingCount(), "what", what));
        }
        return null;
    }

}

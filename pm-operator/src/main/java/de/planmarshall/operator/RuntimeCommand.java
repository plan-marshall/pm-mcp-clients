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
import java.util.LinkedHashMap;
import java.util.List;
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
import de.planmarshall.api.runtime.RuntimeUnavailableException;
import de.planmarshall.api.system.RuntimeLifecycleState;
import de.planmarshall.api.system.RuntimeStatus;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine.Command;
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
        spec.commandLine().usage(spec.commandLine().getOut());
        return 0;
    }

    /**
     * @param drain    whether the drain was asked
     * @param whenDone whether the drain was asked by its script name
     * @param now      whether now was asked
     * @return the choice of when the options answered, or {@code null} for the dialogue
     */
    static RuntimeActDialogue.@Nullable When whenOf(boolean drain, boolean whenDone, boolean now) {
        if (drain || whenDone) {
            return RuntimeActDialogue.When.WHEN_DONE;
        }
        return now ? RuntimeActDialogue.When.NOW : null;
    }

    /**
     * @param spec     the command specification of the verb
     * @param context  the operator context
     * @param drain    whether {@code --drain} was given
     * @param whenDone whether {@code --when-done} was given
     * @param now      whether {@code --now} was given
     * @return {@code 0} when the options agree, {@code 2} when they contradict each other
     */
    static int rejectContradiction(CommandSpec spec, OperatorContext context, boolean drain,
                        boolean whenDone, boolean now) {
        if (!now || !(drain || whenDone)) {
            return 0;
        }
        var err = spec.commandLine().getErr();
        err.println(OperatorStyle.of(context).paint(Style.Role.DANGER,
                            MessageCatalogue.format(context.clientEnvironment().locale(),
                                                "operator.system.timing_conflict", Map.of())));
        err.flush();
        return 2;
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
            var status = StatusCommand.fetch(context.runtime(true));
            var out = spec.commandLine().getOut();
            var locale = context.clientEnvironment().locale();
            var pid = status.get("pid");
            var line = pid != null
                                ? MessageCatalogue.format(locale, "operator.runtime.status_running", Map.of("pid", pid))
                                : MessageCatalogue.format(locale, "operator.runtime.status_running_no_pid", Map.of());
            out.println(OperatorStyle.of(context).paint(Style.Role.RUNNING, line));
            out.flush();
            return 0;
        }
    }

    @Command(name = "stop", description = "Asks the runtime to stop.")
    @OperatorVerb
    static final class StopCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--drain", description = "Stop gracefully after active work completes")
        boolean drain;

        @Option(names = "--when-done", description = "Stop when what runs is done; answers the confirmation")
        boolean whenDone;

        @Option(names = "--now", description = "Stop immediately")
        boolean now;

        @Option(names = "--no-input", description = "Non-interactive mode")
        boolean noInput;

        @Option(names = "--withdraw", description = "Withdraw a requested drain")
        boolean withdraw;

        StopCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            try {
                if (withdraw) {
                    return withdraw(out);
                }
                var contradicted = rejectContradiction(spec, context, drain, whenDone, now);
                if (contradicted != 0) {
                    return contradicted;
                }

                var answer = RuntimeActDialogue.confirm(context, out, spec.commandLine().getErr(),
                                    RuntimeActDialogue.Act.STOP, whenOf(drain, whenDone, now), noInput, null);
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

        private void printProgress(PrintWriter out, boolean stopNow) {
            var locale = context.clientEnvironment().locale();
            var style = OperatorStyle.of(context);
            var line = stoppingLine(locale, readRuntimeStatus(context));
            var role = stopNow ? Style.Role.DANGER : Style.Role.ATTENTION;
            final String fallback;
            if (stopNow) {
                fallback = MessageCatalogue.get(locale, "operator.runtime.status_stopping");
            } else {
                fallback = MessageCatalogue.get(locale, "operator.runtime.status_draining");
            }
            out.println(style.paint(role, PROGRESS_MARK + (line != null ? line : fallback)));
            out.println(style.paint(Style.Role.MUTED,
                                MessageCatalogue.get(locale, "operator.runtime.stop_ways")));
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
                out.println(style.paint(Style.Role.DONE,
                                    MessageCatalogue.format(locale, "system.stopping.withdrawn", Map.of())));
                out.flush();
                return 0;
            }
            var refusal = withdrawRefusal(response);
            if (refusal == null) {
                throw new OperatorRefusedException("runtime stop --withdraw", response);
            }
            var err = spec.commandLine().getErr();
            err.println(style.paint(Style.Role.DANGER, MessageCatalogue.format(locale, refusal, Map.of())));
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

        @Option(names = "--drain", description = "Restart after active work completes")
        boolean drain;

        @Option(names = "--when-done", description = "Restart when what runs is done; answers the confirmation")
        boolean whenDone;

        @Option(names = "--now", description = "Restart immediately")
        boolean now;

        @Option(names = "--no-input", description = "Non-interactive mode")
        boolean noInput;

        RestartCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            var contradicted = rejectContradiction(spec, context, drain, whenDone, now);
            if (contradicted != 0) {
                return contradicted;
            }
            var answer = RuntimeActDialogue.confirm(context, out, spec.commandLine().getErr(),
                                RuntimeActDialogue.Act.RESTART, whenOf(drain, whenDone, now), noInput, null);
            if (answer.when() == null) {
                return answer.exitCode();
            }
            var restartNow = answer.when() == RuntimeActDialogue.When.NOW;

            var body = whenBody(restartNow);
            body.put("then", "restart");

            var response = context.runtime(true).send(
                                HttpRequest.json("POST", OPERATOR_STOP, JsonTree.write(body)));
            if (response.status() == 200 || response.status() == 202) {
                printProgress(out);
                return 0;
            }
            throw new OperatorRefusedException("runtime restart", response);
        }

        private void printProgress(PrintWriter out) {
            var locale = context.clientEnvironment().locale();
            var style = OperatorStyle.of(context);
            var line = stoppingLine(locale, readRuntimeStatus(context));
            var shown = line != null ? line : MessageCatalogue.get(locale, "system.restart.running");
            out.println(style.paint(Style.Role.RUNNING, PROGRESS_MARK + shown));
            out.println(style.paint(Style.Role.MUTED,
                                MessageCatalogue.get(locale, "operator.runtime.restart_ways")));
            out.flush();
        }
    }

    @Command(name = "upgrade", description = "Checks, checks out notes, or upgrades runtime version.")
    @OperatorVerb
    static final class UpgradeCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", arity = "0..1", description = "Version to upgrade to")
        @Nullable
        String version;

        @Option(names = "--check", description = "Check for newer version")
        boolean check;

        @Option(names = "--notes", description = "Display release notes for newer version")
        boolean notes;

        @Option(names = "--withdraw", description = "Withdraw upgrade request")
        boolean withdraw;

        @Option(names = "--drain", description = "Upgrade after active work completes")
        boolean drain;

        @Option(names = "--when-done", description = "Upgrade when what runs is done; answers the confirmation")
        boolean whenDone;

        @Option(names = "--now", description = "Upgrade immediately")
        boolean now;

        @Option(names = "--no-input", description = "Non-interactive mode")
        boolean noInput;

        @Option(names = "--consent", description = "Grant consent for operation")
        @Nullable
        List<String> consent;

        UpgradeCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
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

        private int showNotes(PrintWriter out) throws IOException {
            var encoded = version != null ? OperatorUrlUtil.encodeQueryValue(version) : null;
            var url = "/api/v1/system/release-notes" + (encoded != null ? "?version=" + encoded : "");
            var response = context.runtime(false).send(HttpRequest.get(url));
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
            var installed = installedVersion();
            if (installed.isBlank()) {
                installed = MessageCatalogue.format(locale, "common.unknown", Map.of());
            }
            final String line;
            if (Boolean.TRUE.equals(available) && found != null) {
                line = MessageCatalogue.format(locale, "operator.runtime.upgrade.check_available",
                                    Map.of(PARAM_VERSION, TerminalSanitizer.sanitizeLine(found),
                                                        "date", TerminalSanitizer.sanitizeLine(date),
                                                        PARAM_INSTALLED, installed));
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
            choice.title(MessageCatalogue.format(locale, "operator.runtime.update-consent", Map.of()));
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
            var response = context.runtime(false).send(HttpRequest.delete("/api/v1/operator/runtime/upgrade"));
            var locale = context.clientEnvironment().locale();
            if (response.status() != 200 && response.status() != 204) {
                throw new OperatorRefusedException("runtime upgrade --withdraw", response);
            }
            out.println(OperatorStyle.of(context).paint(Style.Role.DONE,
                                MessageCatalogue.get(locale, "operator.runtime.status_upgrade_withdrawn")));
            out.flush();
            return 0;
        }

        private int executeUpgrade(PrintWriter out) throws IOException {
            var contradicted = rejectContradiction(spec, context, drain, whenDone, now);
            if (contradicted != 0) {
                return contradicted;
            }
            var answer = RuntimeActDialogue.confirm(context, out, spec.commandLine().getErr(),
                                RuntimeActDialogue.Act.UPGRADE, whenOf(drain, whenDone, now), noInput, version);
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
                printProgress(out, target);
                return 0;
            }
            throw new OperatorRefusedException("runtime upgrade", response);
        }

        private void printProgress(PrintWriter out, @Nullable String target) {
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
            out.println(style.paint(Style.Role.MUTED,
                                MessageCatalogue.get(locale, "operator.runtime.upgrade_ways")));
            out.flush();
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
                                ? MessageCatalogue.format(locale, "common.unknown", Map.of())
                                : String.join(", ", status.drainRemainingItems().stream()
                                .map(TerminalSanitizer::sanitizeLine).toList());
            return MessageCatalogue.format(locale, "system.stopping.line",
                                Map.of("count", status.drainRemainingCount(), "what", what));
        }
        return null;
    }

}

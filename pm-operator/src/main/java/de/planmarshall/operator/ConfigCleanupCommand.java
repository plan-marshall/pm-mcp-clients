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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.config.ConfigOrigin;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.MachineSettingsRecord;
import de.planmarshall.api.onboarding.MachineSettingsUpdateRequest;
import de.planmarshall.api.onboarding.MachineSettingsUpdateResult;
import de.planmarshall.api.system.CleanupDurations;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

/**
 * {@code config cleanup}: how long ended work is kept — the machine's durations, or a project's own
 * plans, epics and logs ({@code 26-cleanup.adoc#t-durations}, {@code settings.cleanup-durations},
 * {@code settings.record}).
 */
@Command(name = "cleanup", description = "How long ended work is kept: the durations.")
@OperatorVerb
final class ConfigCleanupCommand implements Callable<Integer>, ChecksItsLine {

    /** The value that means nothing is ever removed. */
    static final int NEVER = -1;

    private static final String VALUE = "value";
    private static final String OPTION = "option";
    private static final String RECORDED_KEY = "operator.cleanup.recorded";
    private static final String DURATIONS_EXPLAIN_KEY = "operator.cleanup.durations.explain";
    private static final int RECORD_KEPT = -1;

    private static final String KIND_PLANS = "plans";
    private static final String KIND_EPICS = "epics";
    private static final String KIND_LOGS = "logs";
    private static final String KIND_REPORTS = "reports";
    private static final String KIND_UNENROLLED = "unenrolled";
    private static final String KIND_REMIND = "remind";

    /** The machine's durations: one per kind, and the postponement. */
    static final List<String> MACHINE_KINDS = List.of(KIND_PLANS, KIND_EPICS, KIND_LOGS,
                        KIND_REPORTS, KIND_UNENROLLED, KIND_REMIND);

    /** A project's own durations: plans, epics and logs only. */
    private static final List<String> PROJECT_KINDS = List.of(KIND_PLANS, KIND_EPICS, KIND_LOGS);

    private static final String CLEANUP_KEY_PREFIX = "cleanup.";
    private static final String AFTER_DAYS_SUFFIX = "_after_days";
    private static final String KEY_CLEANUP_DURATIONS = "cleanup_durations";
    private static final String DURATIONS_STATE = "cleanup.durations";

    @Spec
    CommandSpec spec = CommandSpec.create();
    private final OperatorContext context;

    @Option(names = "--project", description = "Edit this project's own durations")
    @Nullable
    String project;

    @Option(names = "--plans", description = "Days a plan is kept after it ended, or never")
    @Nullable
    String plans;

    @Option(names = "--epics", description = "Days an epic is kept after it ended, or never")
    @Nullable
    String epics;

    @Option(names = "--logs", description = "Days the logs of ended work are kept, or never")
    @Nullable
    String logs;

    @Option(names = "--reports", description = "Days a read report is kept, or never")
    @Nullable
    String reports;

    @Option(names = "--unenrolled", description = "Days an unenrolled project's store is kept, or never")
    @Nullable
    String unenrolled;

    @Option(names = "--remind", description = "Days after which the cleanup asks again")
    @Nullable
    String remind;

    @Option(names = {"-y", "--yes"}, description = "Record the durations without the confirmation")
    boolean yes;

    @Option(names = "--no-input", description = "Never ask; stop at the first choice not given")
    boolean noInput;

    ConfigCleanupCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    /** Refuses a duration that is the machine's only beside a project, and a value that is no number of days. */
    @Override
    public void refuseTheLine() {
        if (project != null && (reports != null || unenrolled != null || remind != null)) {
            throw Usage.refuse(spec, context.locale(), "operator.cleanup.machine_only",
                                Map.of(OPTION, machineOnlyOption()));
        }
        argumentChanges(context.locale());
    }

    @Override
    public Integer call() throws IOException {
        var locale = context.clientEnvironment().locale();
        // What the line itself shows is a usage error, refused before the operator is checked.
        refuseTheLine();
        var changes = argumentChanges(locale);
        context.gate().verify();
        var out = spec.commandLine().getOut();
        // A refused settings read throws the refusal of the runtime's answer, rendered with its cause
        // on stderr by the one handler of every verb.
        var settings = new ConfigCommand(context).readSettings();
        var durations = project == null
                            ? machineDurations(settings.cleanupDurations())
                            : projectDurations(settings.cleanupDurations());
        if (!changes.isEmpty()) {
            durations.putAll(changes);
            return write(out, locale, settings, durations, changes);
        }
        if (!context.isInteractiveTerminal() || noInput) {
            printRows(out, locale, durations);
            out.flush();
            return 0;
        }
        return edit(out, locale, settings, durations, Map.of());
    }

    private String machineOnlyOption() {
        if (reports != null) {
            return "--reports";
        }
        return unenrolled != null ? "--unenrolled" : "--remind";
    }

    private static Map<String, Integer> machineDurations(CleanupDurations machine) {
        var durations = new LinkedHashMap<String, Integer>();
        durations.put(KIND_PLANS, machine.plansAfterDays());
        durations.put(KIND_EPICS, machine.epicsAfterDays());
        durations.put(KIND_LOGS, machine.logsAfterDays());
        durations.put(KIND_REPORTS, machine.reportsAfterDays());
        durations.put(KIND_UNENROLLED, machine.unenrolledAfterDays());
        durations.put(KIND_REMIND, machine.remindAfterDays());
        return durations;
    }

    /**
     * @param machine the machine's durations
     * @return the durations the project view offers: the machine's, a project's own value winning
     * @throws IOException on transport failure
     */
    private Map<String, Integer> projectDurations(CleanupDurations machine) throws IOException {
        var durations = machineDurations(machine);
        var response = context.runtime(true).send(HttpRequest.get(
                            OperatorUrlUtil.appendScope(ConfigCommand.CONFIG_PATH, project, null)));
        if (response.status() != 200) {
            return durations;
        }
        try {
            for (var value : ConfigCommand.parseValues(response.bodyText())) {
                var kind = kindOfKey(value.key());
                var days = numberValue(value.value());
                if (kind != null && days != null) {
                    durations.put(kind, days);
                }
            }
        } catch (IOException _) {
            // an unreadable value list leaves the machine's durations in place
        }
        return durations;
    }

    /**
     * @param value a configuration value as the tree holds it
     * @return its whole number, or {@code null} when it is none
     */
    private static @Nullable Integer numberValue(@Nullable Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof JsonNumber(String text)) {
            try {
                return Integer.valueOf(text.trim());
            } catch (NumberFormatException _) {
                return null;
            }
        }
        return value instanceof Number number ? number.intValue() : null;
    }

    private static @Nullable String kindOfKey(String key) {
        if (!key.startsWith(CLEANUP_KEY_PREFIX) || !key.endsWith(AFTER_DAYS_SUFFIX)) {
            return null;
        }
        var kind = key.substring(CLEANUP_KEY_PREFIX.length(), key.length() - AFTER_DAYS_SUFFIX.length());
        return MACHINE_KINDS.contains(kind) ? kind : null;
    }

    /**
     * @param locale the interface locale
     * @return the durations the arguments name
     * @throws picocli.CommandLine.ParameterException when one of them is no number of days the option takes
     */
    private Map<String, Integer> argumentChanges(String locale) {
        var changes = new LinkedHashMap<String, Integer>();
        for (var entry : givenValues().entrySet()) {
            var days = parseDays(entry.getValue());
            if (days == null || !isAllowed(entry.getKey(), days)) {
                var key = KIND_REMIND.equals(entry.getKey())
                                    ? "operator.cleanup.days_invalid.remind"
                                    : "operator.cleanup.days_invalid";
                throw Usage.refuse(spec, locale, key,
                                    Map.of(OPTION, "--" + entry.getKey(), "min", minimumOf(entry.getKey())));
            }
            changes.put(entry.getKey(), days);
        }
        return changes;
    }

    private Map<String, String> givenValues() {
        var values = new LinkedHashMap<String, String>();
        putIfGiven(values, KIND_PLANS, plans);
        putIfGiven(values, KIND_EPICS, epics);
        putIfGiven(values, KIND_LOGS, logs);
        putIfGiven(values, KIND_REPORTS, reports);
        putIfGiven(values, KIND_UNENROLLED, unenrolled);
        putIfGiven(values, KIND_REMIND, remind);
        return values;
    }

    /** A blank value is given too: it is no number of days, and refused as such. */
    private static void putIfGiven(Map<String, String> values, String kind, @Nullable String value) {
        if (value != null) {
            values.put(kind, value);
        }
    }

    private void printRows(PrintWriter out, String locale, Map<String, Integer> durations) {
        out.println(OperatorStyle.of(context).paint(Style.Role.PLACE, project == null
                            ? MessageCatalogue.format(locale, "operator.cleanup.durations.title", Map.of())
                            : MessageCatalogue.format(locale, "operator.cleanup.durations.title_project",
                            Map.of("project", OutputSafety.stripControlSequences(project)))));
        var kinds = project == null ? MACHINE_KINDS : PROJECT_KINDS;
        // The label is a column as wide as its longest cell, so every value starts at one position.
        var labels = new LinkedHashMap<String, String>();
        int labelWidth = 0;
        for (var kind : kinds) {
            var label = MessageCatalogue.format(locale, "operator.cleanup.durations.kind." + kind, Map.of());
            labels.put(kind, label);
            labelWidth = Math.max(labelWidth, AsciiOutput.cells(out, label));
        }
        int index = 1;
        for (var kind : kinds) {
            var label = Objects.requireNonNull(labels.get(kind), "label");
            out.println(MessageCatalogue.format(locale, "operator.cleanup.durations.row", Map.of(
                                "index", index++,
                                "label", AsciiOutput.pad(out, label, labelWidth),
                                VALUE, rendered(locale, Objects.requireNonNullElse(durations.get(kind),
                                CleanupDurations.DEFAULT_DAYS)))));
        }
        out.println(MessageCatalogue.format(locale, DURATIONS_EXPLAIN_KEY, Map.of()));
    }

    private int edit(PrintWriter out, String locale, MachineSettingsRecord settings,
                        Map<String, Integer> durations, Map<String, Integer> pending) throws IOException {
        var prompt = new StartPrompt(context, out, locale, false);
        var kinds = project == null ? MACHINE_KINDS : PROJECT_KINDS;
        var changes = new LinkedHashMap<>(pending);
        var drop = MessageCatalogue.format(locale, "operator.actions.key.drop", Map.of());
        try {
            while (true) {
                printRows(out, locale, durations);
                out.flush();
                var answer = prompt.askKeys(editorKeys(locale, kinds.size(), drop, changes.isEmpty()), DURATIONS_STATE,
                                    "durations", null,
                                    MessageCatalogue.format(locale, DURATIONS_EXPLAIN_KEY, Map.of()));
                if (PromptKeys.BY_ENTER.equals(answer)) {
                    // The rows above are the ones recorded: Enter is the confirmation of what they show.
                    return changes.isEmpty() ? 0 : recordDurations(out, locale, settings, changes);
                }
                if (drop.equals(answer)) {
                    return deleteProjectDurations(out, locale);
                }
                var kind = kinds.get(Integer.parseInt(answer) - 1);
                var days = askDays(prompt, locale, kind);
                if (days != null) {
                    durations.put(kind, days);
                    changes.put(kind, days);
                }
            }
        } catch (StartPrompt.StartLeftException left) {
            // Leaving sends nothing, whatever was changed on screen.
            return left.leave(out, locale, MessageCatalogue.format(locale, "operator.dialogue.label.durations", Map.of()));
        }
    }

    private PromptKeys editorKeys(String locale, int kinds, String drop, boolean unchanged) {
        var keys = PromptKeys.of(locale).enter(MessageCatalogue.format(locale, unchanged
                            ? "operator.cleanup.durations.keep_all" : "operator.cleanup.durations.record", Map.of()))
                            .numbers(kinds, MessageCatalogue.format(locale, "operator.cleanup.durations.pick", Map.of()));
        if (project != null) {
            keys.key(drop, MessageCatalogue.format(locale, "operator.cleanup.durations.drop_project", Map.of()));
        }
        return keys;
    }

    private int deleteProjectDurations(PrintWriter out, String locale) throws IOException {
        var response = context.runtime(true).send(HttpRequest.get(
                            OperatorUrlUtil.appendScope(ConfigCommand.CONFIG_PATH, project, null)));
        if (response.status() != 200) {
            RefusalRenderer.render(spec.commandLine().getErr(), context,
                                new OperatorRefusedException("config cleanup " + project, response));
            return PmOperator.EXIT_FAILURE;
        }
        var values = ConfigCommand.parseValues(response.bodyText());
        // Whether an override of this run was removed: a conflict left after it does not say nothing was sent.
        var removed = false;
        for (var value : values) {
            var kind = kindOfKey(value.key());
            if (value.origin() == ConfigOrigin.PROJECT && kind != null && PROJECT_KINDS.contains(kind)) {
                var write = ConfigCommand.CONFIG_PATH + "/" + ConfigOrigin.PROJECT.wire() + "/"
                                    + OperatorUrlUtil.encodePathSegment(value.key());
                var change = new ConfigCommand.Change(out, spec.commandLine().getErr(), locale,
                                    OperatorUrlUtil.appendScope(ConfigCommand.CONFIG_PATH, project, null),
                                    OperatorUrlUtil.appendScope(write, project, null), value.key(),
                                    MessageCatalogue.format(locale, "operator.cleanup.durations.dropped", Map.of("what",
                                                        MessageCatalogue.format(locale, "operator.cleanup.durations.kind." + kind, Map.of()))),
                                    "operator.config.unset_failed");
                var outcome = ConfigCommand.writeWithRevision(context, change, true, null, atConflict(), removed);
                if (outcome == ConfigCommand.WriteOutcome.FAILED) {
                    return PmOperator.EXIT_FAILURE;
                }
                if (outcome == ConfigCommand.WriteOutcome.NEEDS_INPUT) {
                    return ConfigAspectRun.EXIT_MISSING_INPUT;
                }
                removed |= outcome == ConfigCommand.WriteOutcome.APPLIED;
            }
        }
        return 0;
    }

    private @Nullable Integer askDays(StartPrompt prompt, String locale, String kind) {
        var out = spec.commandLine().getOut();
        var askKey = KIND_REMIND.equals(kind) ? "operator.cleanup.ask_days.remind" : "operator.cleanup.ask_days";
        var minKey = KIND_REMIND.equals(kind) ? "operator.cleanup.durations.minimum.remind" : "operator.cleanup.durations.minimum";
        while (true) {
            var answer = prompt.askField(MessageCatalogue.format(locale, askKey, Map.of("min", minimumOf(kind))),
                                DURATIONS_STATE, kind, null,
                                MessageCatalogue.format(locale, DURATIONS_EXPLAIN_KEY, Map.of()),
                                MessageCatalogue.format(locale, "operator.dialogue.enter_keep", Map.of()));
            if (answer.isBlank()) {
                return null;
            }
            var days = parseDays(answer);
            if (days != null && isAllowed(kind, days)) {
                return days;
            }
            out.println(MessageCatalogue.format(locale, minKey,
                                Map.of("min", minimumOf(kind))));
        }
    }

    private int write(PrintWriter out, String locale, MachineSettingsRecord settings,
                        Map<String, Integer> durations, Map<String, Integer> changes) throws IOException {
        if (!yes) {
            if (!context.isInteractiveTerminal() || noInput) {
                printRows(out, locale, durations);
                out.println(MessageCatalogue.format(locale, "operator.config.needs_choice", Map.of(OPTION, "--yes")));
                out.flush();
                return StartPrompt.EXIT_NOT_FINISHED;
            }
            return edit(out, locale, settings, durations, changes);
        }
        return recordDurations(out, locale, settings, changes);
    }

    private int recordDurations(PrintWriter out, String locale, MachineSettingsRecord settings, Map<String, Integer> changes)
                        throws IOException {
        if (project == null) {
            var recorded = recordMachine(out, locale, settings, changes);
            if (recorded == RECORD_KEPT) {
                return 0;
            }
            if (recorded != 0) {
                return recorded;
            }
            printRecorded(out, locale, changes);
            out.flush();
            return 0;
        }
        return recordProject(out, locale, changes);
    }

    private int recordMachine(PrintWriter out, String locale, MachineSettingsRecord settings,
                        Map<String, Integer> changes) throws IOException {
        var recordDurations = merged(settings.cleanupDurations(), changes);
        var targetRevision = settings.revision();
        var again = false;
        while (true) {
            var response = sendMachineWrite(recordDurations, targetRevision);
            if (response.status() == 200 || response.status() == 204) {
                return 0;
            }
            if (response.status() != 409) {
                RefusalRenderer.render(spec.commandLine().getErr(), context,
                                    new OperatorRefusedException("config cleanup", response));
                return PmOperator.EXIT_FAILURE;
            }
            var conflict = conflictOf(response, yes && again);
            again = true;
            var stop = stopAtConflict(out, locale, conflict);
            if (stop != null) {
                return stop;
            }
            targetRevision = conflict.revision();
            var current = currentDurationsOf(conflict.currentValue());
            if (current == null) {
                current = rereadCleanupDurations();
            }
            if (current == null) {
                var err = spec.commandLine().getErr();
                err.println(OperatorStyle.refused(MessageCatalogue.format(locale, ConfigCommand.NO_SETTING, Map.of())));
                err.flush();
                return PmOperator.EXIT_FAILURE;
            }
            // Only the durations this run asked for change: a concurrent edit to another one stays.
            recordDurations = merged(current, changes);
        }
    }

    /**
     * @param response a {@code 409} answer to the machine write
     * @param last     whether the run answers no further conflict: {@code --yes} applied its values again already
     * @return what the conflict names
     * @throws OperatorRefusedException the runtime's refusal, for the last conflict and for one whose body
     *                                  cannot be read, which names no value
     */
    private static MachineSettingsUpdateResult conflictOf(HttpResponse response, boolean last)
                        throws OperatorRefusedException {
        try {
            if (!last) {
                return MachineSettingsUpdateResult.fromJson(response.bodyText());
            }
        } catch (IOException _) {
            // Refused below.
        }
        throw new OperatorRefusedException("config cleanup", response);
    }

    private HttpResponse sendMachineWrite(CleanupDurations durations, int revision) throws IOException {
        var request = new MachineSettingsUpdateRequest(KEY_CLEANUP_DURATIONS, durations.toJson(), revision);
        return context.runtime(true).send(HttpRequest.json("PUT", ConfigCommand.MACHINE_SETTINGS_PATH,
                            request.toJson()));
    }

    /**
     * Names the change made meanwhile. {@code --yes} answers it as it does for a consent and the documents
     * mode: the run applies its values again, also under {@code --no-input}, which comes this far only with
     * {@code --yes}.
     *
     * @return the exit code the run stops with at the conflict, or {@code null} when it retries
     */
    private @Nullable Integer stopAtConflict(PrintWriter out, String locale,
                        MachineSettingsUpdateResult conflict) throws IOException {
        var rendered = renderedCleanupConflict(locale, conflict.currentValue());
        out.println(MessageCatalogue.format(locale, "common.conflict.changed", Map.of(VALUE, rendered)));
        out.flush();
        if (yes) {
            return null;
        }
        if (!context.isInteractiveTerminal()) {
            out.println(MessageCatalogue.format(locale, ConfigCommand.NO_SETTING, Map.of()));
            out.flush();
            return ConfigAspectRun.EXIT_MISSING_INPUT;
        }
        if (!ConfigCommand.applyAgain(context, out, locale)) {
            out.println(MessageCatalogue.format(locale, ConfigCommand.NO_SETTING, Map.of()));
            out.flush();
            return RECORD_KEPT;
        }
        return null;
    }

    private static String renderedCleanupConflict(String locale, @Nullable String currentValue) {
        if (currentValue == null || currentValue.isBlank()) {
            return MessageCatalogue.format(locale, "common.none", Map.of());
        }
        try {
            var durations = CleanupDurations.fromJson(currentValue);
            return MessageCatalogue.format(locale, "operator.settings.cleanup.value",
                                Map.of("days", durations.plansAfterDays(), KIND_REMIND, durations.remindAfterDays()));
        } catch (IOException _) {
            return TerminalSanitizer.sanitizeLine(currentValue);
        }
    }

    /**
     * @return what every write of this run does at a conflict: {@code --yes} applies it once more
     */
    private ConfigCommand.AtConflict atConflict() {
        return yes ? ConfigCommand.AtConflict.APPLY : ConfigCommand.AtConflict.of(noInput);
    }

    private int recordProject(PrintWriter out, String locale, Map<String, Integer> changes) throws IOException {
        var applied = new LinkedHashMap<String, Integer>();
        var kept = new LinkedHashMap<String, Integer>();
        for (var entry : changes.entrySet()) {
            var key = CLEANUP_KEY_PREFIX + entry.getKey() + AFTER_DAYS_SUFFIX;
            var write = ConfigCommand.CONFIG_PATH + "/" + ConfigOrigin.PROJECT.wire() + "/"
                                + OperatorUrlUtil.encodePathSegment(key);
            var change = new ConfigCommand.Change(out, spec.commandLine().getErr(), locale,
                                OperatorUrlUtil.appendScope(ConfigCommand.CONFIG_PATH, project, null),
                                OperatorUrlUtil.appendScope(write, project, null), key, "",
                                "operator.config.set_failed");
            ConfigCommand.WriteOutcome outcome;
            try {
                outcome = ConfigCommand.writeWithRevision(context, change, false, entry.getValue(),
                                    atConflict(), !applied.isEmpty());
            } catch (StartPrompt.StartLeftException | IOException ended) {
                printRecordedBefore(out, locale, applied);
                throw ended;
            }
            if (outcome == ConfigCommand.WriteOutcome.FAILED) {
                printRecordedBefore(out, locale, applied);
                return PmOperator.EXIT_FAILURE;
            }
            if (outcome == ConfigCommand.WriteOutcome.NEEDS_INPUT) {
                printRecordedBefore(out, locale, applied);
                return ConfigAspectRun.EXIT_MISSING_INPUT;
            }
            if (outcome == ConfigCommand.WriteOutcome.APPLIED) {
                applied.put(entry.getKey(), entry.getValue());
            } else if (outcome == ConfigCommand.WriteOutcome.KEPT) {
                kept.put(entry.getKey(), entry.getValue());
            }
        }
        if (!applied.isEmpty()) {
            printRecorded(out, locale, applied);
        }
        if (!kept.isEmpty()) {
            // The runtime kept its own value, never the one this run tried to write.
            out.println(MessageCatalogue.format(locale, "operator.cleanup.durations.kept_unchanged", Map.of()));
        }
        out.flush();
        return 0;
    }

    /** What was recorded before a write that did not end well stays recorded, and is said. */
    private void printRecordedBefore(PrintWriter out, String locale, Map<String, Integer> recorded) {
        if (!recorded.isEmpty()) {
            printRecorded(out, locale, recorded);
            out.flush();
        }
    }

    /** Prints which durations were recorded, as the success line of the verb. */
    private void printRecorded(PrintWriter out, String locale, Map<String, Integer> recorded) {
        out.println(OperatorStyle.done(MessageCatalogue.format(locale, RECORDED_KEY,
                            Map.of("what", whatOf(locale, recorded))), OperatorStyle.of(context)));
    }

    private String whatOf(String locale, Map<String, Integer> changes) {
        var parts = new ArrayList<String>();
        for (var entry : changes.entrySet()) {
            parts.add(MessageCatalogue.format(locale, "operator.cleanup.durations.kind." + entry.getKey(), Map.of())
                                + " " + rendered(locale, entry.getValue()));
        }
        return String.join(", ", parts);
    }

    private static String rendered(String locale, int days) {
        return days == NEVER
                            ? MessageCatalogue.format(locale, "operator.cleanup.durations.never", Map.of())
                            : MessageCatalogue.format(locale, "operator.cleanup.durations.after", Map.of("days", days));
    }

    /**
     * @param base      the durations in force
     * @param requested the kinds this run changes
     * @return the base with the requested kinds replaced, every other kind as it was
     */
    private static CleanupDurations merged(CleanupDurations base, Map<String, Integer> requested) {
        return new CleanupDurations(
                            requested.getOrDefault(KIND_PLANS, base.plansAfterDays()),
                            requested.getOrDefault(KIND_EPICS, base.epicsAfterDays()),
                            requested.getOrDefault(KIND_LOGS, base.logsAfterDays()),
                            requested.getOrDefault(KIND_REPORTS, base.reportsAfterDays()),
                            requested.getOrDefault(KIND_UNENROLLED, base.unenrolledAfterDays()),
                            requested.getOrDefault(KIND_REMIND, base.remindAfterDays()));
    }

    /**
     * @param currentValue the conflict's current value, as the runtime sent it
     * @return the durations it names, or {@code null} when it names none this client can read
     */
    private static @Nullable CleanupDurations currentDurationsOf(@Nullable String currentValue) {
        if (currentValue == null || currentValue.isBlank()) {
            return null;
        }
        // A runtime may hand the value over already escaped; both spellings name the same map.
        var text = currentValue.contains("\\\"") ? currentValue.replace("\\\"", "\"") : currentValue;
        try {
            return CleanupDurations.fromJson(text);
        } catch (IOException _) {
            return null;
        }
    }

    /**
     * @return the durations the machine settings hold now, or {@code null} when they cannot be read
     */
    private @Nullable CleanupDurations rereadCleanupDurations() {
        try {
            var settings = new ConfigCommand(context).readSettingsQuiet();
            return settings != null ? settings.cleanupDurations() : null;
        } catch (IOException _) {
            return null;
        }
    }

    private static int minimumOf(String kind) {
        return KIND_REMIND.equals(kind) ? CleanupDurations.MINIMUM_REMIND_DAYS
                            : CleanupDurations.MINIMUM_RETENTION_DAYS;
    }

    private static boolean isAllowed(String kind, int days) {
        // The postponement always names days: `never` is a retention value alone (26-cleanup.adoc#commands).
        return days >= minimumOf(kind) || (days == NEVER && !KIND_REMIND.equals(kind));
    }

    /**
     * @param text a day count, or {@code never}
     * @return the days, {@link #NEVER} for never, or {@code null} when the text is no such value
     */
    static @Nullable Integer parseDays(String text) {
        var trimmed = text.trim();
        if ("never".equalsIgnoreCase(trimmed) || "nie".equalsIgnoreCase(trimmed)) {
            return NEVER;
        }
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException _) {
            return null;
        }
    }
}

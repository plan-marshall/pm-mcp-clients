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
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.config.AspectOwnedKeys;
import de.planmarshall.api.config.ConfigCheckFinding;
import de.planmarshall.api.config.ConfigCheckRequest;
import de.planmarshall.api.config.ConfigCheckResult;
import de.planmarshall.api.config.ConfigFindingClass;
import de.planmarshall.api.config.ConfigOrigin;
import de.planmarshall.api.config.ConfigValueChange;
import de.planmarshall.api.config.ConfigValueResource;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.onboarding.ConsentRecord;
import de.planmarshall.api.onboarding.DocumentsMode;
import de.planmarshall.api.onboarding.MachineCredentialStatus;
import de.planmarshall.api.onboarding.MachineSettingsRecord;
import de.planmarshall.api.onboarding.MachineSettingsUpdateRequest;
import de.planmarshall.api.onboarding.MachineSettingsUpdateResult;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParseResult;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator config}: machine and project settings management (01-commands.adoc#commands,
 * 08-transcripts-later.adoc#t-settings).
 */
@Command(name = "config", description = "Manages machine and project configuration.",
                    subcommands = {
                                        ConfigCommand.ShowCommand.class,
                                        ConfigCommand.CheckCommand.class,
                                        ConfigCommand.SetCommand.class,
                                        ConfigCommand.UnsetCommand.class,
                                        ConfigCommand.LanguageCommand.class,
                                        ConfigCommand.HarnessesCommand.class,
                                        ConfigCommand.ModelsCommand.class,
                                        ConfigCommand.RolesCommand.class,
                                        ConfigCommand.CredentialsCommand.class,
                                        ConfigCommand.ProvidersCommand.class,
                                        ConfigCommand.PlanDefaultsCommand.class,
                                        ConfigCommand.ConsentsCommand.class,
                                        ConfigCommand.DocumentsCommand.class,
                                        ConfigCleanupCommand.class
                    })
@OperatorVerb
@SuppressWarnings("java:S1075")
public final class ConfigCommand implements Callable<Integer> {

    static final String CONFIG_PATH = "/api/v1/config";
    static final String MACHINE_SETTINGS_PATH = "/api/v1/machine/settings";
    private static final String LANGUAGE = "language";
    private static final String CONSENTS_LABEL = "operator.dialogue.label.consents";
    private static final String HARNESSES = "harnesses";
    private static final String MODELS = "models";
    private static final String ROLES = "roles";
    private static final String PROVIDERS = "providers";
    private static final String PLAN_DEFAULTS = "plan-defaults";
    private static final String DOCUMENTS_TEXT_PREFIX = "onboard.settings.documents.";
    private static final String ONE_LEVEL = "operator.config.one_level";
    private static final String CONFIG_VERB = "config";
    private static final String MACHINE_OPTION = "--machine";
    private static final String DOCUMENTS = "documents";
    private static final String CREDENTIALS = "credentials";
    private static final String CONSENTS = "consents";
    private static final String CLEANUP = "cleanup";
    private static final String SHOW = "show";
    private static final String ROTATE = "rotate";
    private static final String VALUE = "value";
    private static final String ID = "id";

    private static final String PROJECT_OPTION = "--project";
    private static final String PLAN_OPTION = "--plan";
    /** The verb that writes a key no aspect owns. */
    private static final String SET_VERB = "set";
    private static final String INDEX = "index";
    private static final String TITLE = "title";
    private static final String ASPECT = "aspect";
    private static final String REASON = "reason";
    private static final String CONFLICT = "conflict";
    private static final String ERROR = "error";
    private static final String CHANGE = "change";
    private static final String CHANGE_AT = "change_at";
    private static final String COMMAND = "command";
    private static final String ITEM_NAME = "name";
    private static final String LEVEL = "level";
    private static final String SHOW_UNREADABLE = "operator.config.show.unreadable";
    private static final String CHECK_UNREADABLE = "operator.config.check.unreadable";
    static final String NO_SETTING = "operator.settings.no_setting";
    private static final String CONFLICT_CHANGED = "common.conflict.changed";
    private static final String KEY = "key";
    private static final String COUNT = "count";
    private static final String KEEP_CURRENT = "operator.actions.key.keep_current";
    private static final String DEVICES_PATH = "/api/v1/web/devices";

    /**
     * @return the URI of the paired-device list, shared with the web command
     */
    static String webDevicesPath() {
        return DEVICES_PATH;
    }

    private static final String WEB_VERB = "web";
    private static final String DEVICES_VERB = "devices";
    private static final String DOCUMENTS_LABEL = "operator.dialogue.label.documents";
    private static final String NO_EXPLANATION = "operator.dialogue.no_explanation";
    private static final String CONSENTS_NONE = "operator.consents.none";
    private static final String CONSENTS_NEEDS_CHOICE = "operator.consents.needs_choice";
    private static final String NO_CONSENT_ID = "common.consent.withdraw.no_id";
    private static final String PROJECT_NAME = "project";
    private static final String NEEDS_CHOICE = "operator.common.needs_choice";
    private static final String OPTION = "option";

    /**
     * @param aspect an aspect of the machine onboarding
     * @return the {@code config <aspect>} verb that runs it again
     */
    static String verbOf(OnboardingAspect aspect) {
        return switch (aspect) {
            case LANGUAGE -> LANGUAGE;
            case HARNESSES -> HARNESSES;
            case MODELS -> MODELS;
            case ROLES -> ROLES;
            case CREDENTIALS -> CREDENTIALS;
            case PROVIDERS -> PROVIDERS;
            case PLANS -> PLAN_DEFAULTS;
        };
    }

    /** The catalogue prefixes a configuration value's text is looked up in, in this order. */
    private static final List<String> VALUE_TEXT_KEYS = List.of(
                        "onboard.value.",
                        "unit.",
                        DOCUMENTS_TEXT_PREFIX);

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    /** With it the list of settings is printed and no entry is asked for. */
    @Option(names = "--no-input", description = "Never ask; print the settings and end")
    boolean noInput;

    ConfigCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() throws IOException {
        var out = spec.commandLine().getOut();
        var locale = context.clientEnvironment().locale();
        // A refused read throws its refusal, which the one handler of every verb renders with its
        // cause on stderr.
        var settings = readSettingsQuiet();
        var items = settings != null ? itemsOf(locale, settings, devicesItem(locale)) : itemsOfValues(locale);
        if (noInput || !context.isInteractiveTerminal() || items.isEmpty()) {
            printSettings(out, locale, items);
            out.flush();
            return 0;
        }
        var done = false;
        while (true) {
            printSettings(out, locale, items);
            out.flush();
            var chosen = readMenuChoice(out, locale, items, done);
            if (chosen == null) {
                return 0;
            }
            var code = PmOperator.execute(context, out, out, chosen.command().toArray(new String[0]));
            if (code == StartPrompt.EXIT_INTERRUPTED) {
                out.flush();
                return code;
            }
            done |= code == 0;
            settings = readSettingsQuiet();
            items = settings != null ? itemsOf(locale, settings, devicesItem(locale)) : itemsOfValues(locale);
            if (items.isEmpty()) {
                printSettings(out, locale, items);
                out.flush();
                return 0;
            }
        }
    }

    /**
     * @param done whether an entry of this run was carried out: leaving the list then owes nothing
     * @return the chosen entry, or {@code null} when the list was left after one was carried out
     */
    private @Nullable Item readMenuChoice(PrintWriter out, String locale, List<Item> items, boolean done)
                        throws IOException {
        try (var lease = context.openTerminal()) {
            var prompt = StartPrompt.on(context, out, lease.terminal(), locale);
            var promptKeys = new PromptKeys[1];
            var keys = PromptKeys.of(locale).numbers(items.size(), MessageCatalogue.format(locale,
                                "operator.settings.open_prompt", Map.of()))
                                .explainingItems(number -> {
                                    if (number > items.size()) {
                                        return MessageCatalogue.format(locale, "operator.dialogue.not_offered",
                                                            Map.of("input", "?" + number,
                                                                                "offered", promptKeys[0].offered()));
                                    }
                                    var item = items.get(number - 1);
                                    return MessageCatalogue.format(locale, "operator.settings.explain_item",
                                                        Map.of(INDEX, number, ITEM_NAME, item.label(),
                                                                            VALUE, item.value(),
                                                                            COMMAND, item.typed()));
                                });
            promptKeys[0] = keys;
            var label = "operator.dialogue.label.machine_settings";
            var explanation = MessageCatalogue.format(locale, "operator.settings.explain_open", Map.of());
            var answer = done ? prompt.askAgain(keys, label, explanation) : prompt.askOnce(keys, label, explanation);
            return answer == null ? null : items.get(Integer.parseInt(answer) - 1);
        }
    }

    /**
     * @param locale the operator's locale
     * @return the refusal of a configuration body this client cannot read: a local refusal, since the
     *         runtime answered and named nothing
     */
    private static OperatorRefusedException unreadable(String locale) {
        return new OperatorRefusedException(MessageCatalogue.format(locale, SHOW_UNREADABLE, Map.of()));
    }

    /**
     * One row of the settings overview: the group it belongs to, the label, the value, and the
     * command the number runs.
     *
     * @param group   the catalogue key of the group's title, or {@code null} for a row without one
     * @param label   the row's label as the catalogue names it
     * @param value   the row's value as the screen shows it
     * @param command the verb with its arguments, without the program name
     */
    private record Item(@Nullable String group, String label, String value, List<String> command) {

        /** The command as it is typed: a word the shell would split is quoted, which the run of it never is. */
        String typed() {
            return command.stream().map(de.planmarshall.operator.CredentialsCommand::shellQuote)
                                .collect(Collectors.joining(" "));
        }
    }

    /** The widest label column: a longer label is shortened, so the value column stays narrow. */
    private static final int LABEL_COLUMN = 24;

    /**
     * Reads the machine settings, where a runtime that reports none is an answer, not a refusal.
     *
     * @return the settings, or {@code null} when the runtime serves no machine settings (404)
     * @throws OperatorRefusedException when the runtime refuses the read, or answers with a body this
     *                                  client cannot read
     * @throws IOException              on transport failure
     */
    @Nullable
    MachineSettingsRecord readSettingsQuiet() throws IOException {
        var response = context.runtime(true).send(HttpRequest.get(MACHINE_SETTINGS_PATH));
        if (response.status() == 404) {
            return null;
        }
        return settingsOf(response);
    }

    /**
     * Reads the machine settings an act needs: a runtime that serves none refuses the act with the
     * refusal of its answer.
     *
     * @return the settings
     * @throws OperatorRefusedException when the runtime refuses the read or serves no settings, or
     *                                  answers with a body this client cannot read
     * @throws IOException              on transport failure
     */
    MachineSettingsRecord readSettings() throws IOException {
        return settingsOf(context.runtime(true).send(HttpRequest.get(MACHINE_SETTINGS_PATH)));
    }

    private MachineSettingsRecord settingsOf(HttpResponse response) throws IOException {
        if (response.status() != 200) {
            throw new OperatorRefusedException(CONFIG_VERB, response);
        }
        try {
            return MachineSettingsRecord.fromJson(response.bodyText());
        } catch (IOException _) {
            throw unreadable(context.clientEnvironment().locale());
        }
    }

    /**
     * @param locale the interface locale
     * @param settings the machine's settings
     * @return the overview's rows, in the order the prompt offers them
     */
    private static List<Item> itemsOf(String locale, MachineSettingsRecord settings, @Nullable Item devices) {
        var items = new ArrayList<Item>();
        for (int index = 0; index < settings.aspects().size(); index++) {
            var aspect = settings.aspects().get(index);
            var verb = verbOf(aspect.aspect());
            items.add(new Item("operator.settings.aspects.title",
                                MessageCatalogue.format(locale, aspect.aspect().stepNameKey(), Map.of()),
                                localizedSummary(locale, aspect.aspect(), aspect.summary()),
                                List.of(CONFIG_VERB, verb)));
        }
        for (var credential : settings.credentials()) {
            items.add(new Item("operator.settings.tokens.title", TerminalSanitizer.sanitizeLine(credential.key()),
                                providerLine(locale, credential),
                                List.of(CREDENTIALS, ROTATE, credential.key())));
        }
        items.add(new Item(null,
                            MessageCatalogue.format(locale, "operator.settings.consents.title", Map.of()),
                            String.valueOf(settings.consents().size()), List.of(CONFIG_VERB, CONSENTS)));
        items.add(new Item(null,
                            MessageCatalogue.format(locale, "operator.settings.documents.title", Map.of()),
                            MessageCatalogue.format(locale,
                                                DOCUMENTS_TEXT_PREFIX + settings.documentsMode().wireValue(), Map.of()),
                            List.of(CONFIG_VERB, DOCUMENTS)));
        if (devices != null) {
            items.add(devices);
        }
        items.add(new Item(null,
                            MessageCatalogue.format(locale, "operator.settings.cleanup.title", Map.of()),
                            MessageCatalogue.format(locale, "operator.settings.cleanup.value", Map.of(
                                                "days", settings.cleanupDurations().plansAfterDays(),
                                                "remind", settings.cleanupDurations().remindAfterDays())),
                            List.of(CONFIG_VERB, CLEANUP)));
        return List.copyOf(items);
    }

    /**
     * Reads the paired devices and the listener as the web devices view reads them, so the overview
     * shows one row that opens that view.
     *
     * @param locale the interface locale
     * @return the row, or {@code null} when the runtime serves no device list
     * @throws IOException on transport failure
     */
    private @Nullable Item devicesItem(String locale) throws IOException {
        var response = context.runtime(true).send(HttpRequest.get(DEVICES_PATH));
        if (response.status() != 200) {
            return null;
        }
        List<?> devices;
        try {
            var parsed = JsonTree.parse(response.bodyText());
            if (!(parsed instanceof List<?> list)) {
                return null;
            }
            devices = list;
        } catch (IOException _) {
            return null;
        }
        // an unreadable status is never drawn as on (paired-devices.adoc#listener-off)
        var listener = switch (WebCommand.networkListenerState(context.runtime(true))) {
            case "on" -> "operator.settings.devices.listener_on";
            case "off" -> "operator.settings.devices.listener_off";
            default -> "operator.settings.devices.listener_unknown";
        };
        return new Item(null, MessageCatalogue.format(locale, "operator.settings.devices.title", Map.of()),
                            MessageCatalogue.format(locale, "operator.settings.devices.value", Map.of(
                                                COUNT, devices.size(),
                                                "listener", MessageCatalogue.format(locale, listener, Map.of()))),
                            List.of(WEB_VERB, DEVICES_VERB));
    }

    /**
     * The overview of a runtime that reports no machine settings: the effective values it serves
     * through {@code GET /api/v1/config} ({@code 02-levels.adoc#origins}).
     *
     * @param locale the interface locale
     * @return the overview's rows
     * @throws OperatorRefusedException when the runtime refuses the read
     * @throws IOException              on transport failure
     */
    private List<Item> itemsOfValues(String locale) throws IOException {
        var values = readValues(locale);
        var items = new ArrayList<Item>();
        for (var value : values) {
            items.add(new Item(null, TerminalSanitizer.sanitizeLine(value.key()), renderedValue(locale, value),
                                List.of(CONFIG_VERB, SHOW, value.key())));
        }
        return List.copyOf(items);
    }

    private static String providerLine(String locale, MachineCredentialStatus credential) {
        return TerminalSanitizer.sanitizeLine(credential.provider()) + Glyphs.SEP
                            + TerminalSanitizer.sanitizeLine(credential.kind()) + Glyphs.SEP + expiryText(locale, credential);
    }

    /**
     * Renders the overview with the values in one column and the prompt on a line of its own
     * ({@code CLI-UC-F-05}): the index is right-aligned and the label padded to the widest one, so a
     * value starts in the same column on every row.
     */
    private void printSettings(PrintWriter out, String locale, List<Item> items) {
        out.println(OperatorStyle.of(context).paint(Style.Role.PLACE, MessageCatalogue.format(locale,
                            "operator.settings.header",
                            Map.of(TITLE, MessageCatalogue.format(locale, "onboard.settings.title", Map.of())))));
        printItems(out, locale, items);
        if (items.isEmpty()) {
            out.println(MessageCatalogue.format(locale, "operator.settings.none", Map.of()));
        }
    }

    /**
     * @param locale  the interface locale
     * @param aspect  the aspect the summary describes
     * @param summary the runtime's summary text
     * @return the summary in the interface language, never the runtime's English words
     */
    static String localizedSummary(String locale, OnboardingAspect aspect, String summary) {
        var clean = TerminalSanitizer.sanitizeLine(summary);
        if (!locale.toLowerCase(Locale.ROOT).startsWith("de")) {
            return clean;
        }
        if (aspect == OnboardingAspect.MODELS || summary.contains("models on")
                            || summary.contains(MODELS)) {
            var modelsOn = modelsOnHarnesses(summary);
            if (modelsOn != null) {
                return modelsOn;
            }
            var marker = ", models ";
            var split = summary.indexOf(marker);
            if (split > 0 && split + marker.length() < summary.length()) {
                return germanLanguage(summary.substring(0, split), locale) + ", Modelle "
                                    + germanLanguage(summary.substring(split + marker.length()), locale);
            }
        }
        var roles = rolesCount(summary);
        if (roles != null) {
            return roles;
        }
        return clean.replace("(default)", "(Vorgabe)")
                            .replace("not ready", "nicht bereit")
                            .replace("ready", "bereit");
    }

    private static @Nullable String modelsOnHarnesses(String summary) {
        var marker = " models on ";
        var tail = " harnesses";
        if (!summary.endsWith(tail)) {
            return null;
        }
        var split = summary.indexOf(marker);
        if (split <= 0) {
            return null;
        }
        var first = summary.substring(0, split);
        var second = summary.substring(split + marker.length(), summary.length() - tail.length());
        return isDigits(first) && isDigits(second)
                            ? first + " Modelle auf " + second + " Harnesses"
                            : null;
    }

    private static @Nullable String rolesCount(String summary) {
        var marker = " roles";
        var split = summary.indexOf(marker);
        if (split <= 0) {
            return null;
        }
        var count = summary.substring(0, split);
        return isDigits(count) ? count + " Rollen" : null;
    }

    private static boolean isDigits(String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (int index = 0; index < text.length(); index++) {
            if (!Character.isDigit(text.charAt(index))) {
                return false;
            }
        }
        return true;
    }

    private static String germanLanguage(String word, String locale) {
        var key = "onboard.value." + word.toLowerCase(Locale.ROOT);
        if (MessageCatalogue.hasKey(locale, key)) {
            return MessageCatalogue.format(locale, key, Map.of());
        }
        return switch (word) {
            case "English" -> "Englisch";
            case "Deutsch" -> "Deutsch";
            default -> word;
        };
    }

    private void printItems(PrintWriter out, String locale, List<Item> items) {
        var style = OperatorStyle.of(context);
        int indexWidth = String.valueOf(Math.max(items.size(), 1)).length();
        int labelWidth = 0;
        for (var item : items) {
            labelWidth = Math.max(labelWidth, AsciiOutput.cells(out, item.label()));
        }
        // No label is cut: the column ends at its limit, and a longer label moves only its own row.
        labelWidth = Math.min(labelWidth, LABEL_COLUMN);
        int number = 1;
        @Nullable String group = null;
        for (var item : items) {
            var itemGroup = item.group();
            if (itemGroup == null) {
                if (group != null) {
                    out.println();
                    group = null;
                }
            } else if (!itemGroup.equals(group)) {
                if (group != null) {
                    out.println();
                }
                group = itemGroup;
                out.println("  " + style.paint(Style.Role.PLACE, MessageCatalogue.format(locale, itemGroup, Map.of())));
            }
            out.println(MessageCatalogue.format(locale, "operator.settings.row", Map.of(
                                INDEX, rightAligned(String.valueOf(number++), indexWidth),
                                "name", AsciiOutput.pad(out, item.label(), labelWidth),
                                VALUE, OperatorStyle.paintWarning(item.value(), style))));
        }
    }

    private static String rightAligned(String text, int width) {
        var padded = new StringBuilder();
        for (int index = text.length(); index < width; index++) {
            padded.append(' ');
        }
        return padded + text;
    }

    /**
     * @param locale the operator's locale
     * @return the effective values the runtime serves through {@code GET /api/v1/config}
     * @throws OperatorRefusedException when the runtime refuses the read or serves a body this client
     *                                  cannot read
     * @throws IOException              on transport failure
     */
    private List<ConfigValueResource> readValues(String locale) throws IOException {
        var response = context.runtime(true).send(HttpRequest.get(CONFIG_PATH));
        if (response.status() != 200) {
            throw new OperatorRefusedException(CONFIG_VERB, response);
        }
        try {
            return parseValues(response.bodyText());
        } catch (IOException _) {
            throw unreadable(locale);
        }
    }

    /**
     * @param body the {@code GET /api/v1/config} body
     * @return the values it carries
     * @throws IOException when the body is neither a list of values nor one value
     */
    static List<ConfigValueResource> parseValues(String body) throws IOException {
        var parsed = JsonTree.parse(body);
        var elements = JsonTree.asArray(parsed);
        if (elements != null) {
            var values = new ArrayList<ConfigValueResource>();
            for (var element : elements) {
                var map = JsonTree.asObject(element);
                if (map == null) {
                    throw new IOException("the configuration carried no value object");
                }
                values.add(ConfigValueResource.fromMap(map));
            }
            return List.copyOf(values);
        }
        var single = JsonTree.asObject(parsed);
        if (single == null) {
            throw new IOException("the configuration carried no value");
        }
        return List.of(ConfigValueResource.fromMap(single));
    }

    /**
     * @param values the effective values
     * @param key    a key, a key prefix or an aspect name, or {@code null} for all
     * @return the values the argument selects
     */
    private static List<ConfigValueResource> select(List<ConfigValueResource> values, @Nullable String key) {
        if (key == null || key.isBlank()) {
            return values;
        }
        var selected = new ArrayList<ConfigValueResource>();
        for (var value : values) {
            if (value.key().equals(key) || value.key().startsWith(key + ".")
                                || AspectOwnedKeys.owningAspect(value.key()).map(key::equals).orElse(false)) {
                selected.add(value);
            }
        }
        return List.copyOf(selected);
    }

    /**
     * What {@code config show} was asked for: the level, and whether the console prints the answer.
     *
     * @param locale  the interface locale
     * @param project the project level's id, or {@code null}
     * @param plan    the plan level's id, or {@code null}
     * @param console whether the verb runs in the console, where a command is named without the binary
     * @param config  the {@code config} verb with its registered sub-verbs, which say the levels each takes;
     *                {@code null} where the verb was built without it, so that no level is known
     */
    private record Shown(String locale, @Nullable String project, @Nullable String plan, boolean console,
    @Nullable CommandLine config) {

        String level() {
            if (plan != null) {
                return showText(locale, "level.plan", Map.of(ID, TerminalSanitizer.sanitizeLine(plan)));
            }
            if (project != null) {
                return showText(locale, "level.project", Map.of(ID, TerminalSanitizer.sanitizeLine(project)));
            }
            return showText(locale, "level.machine", Map.of());
        }

        /**
         * The line that names the command which changes what a block shows. The command addresses the
         * level that was asked for where its verb takes that level; otherwise the nearest level the
         * verb takes, which the line then names: a plan's block the project level (the project is not
         * known here, so its id is a placeholder), and every block the machine level. Which levels a
         * verb takes is read from its registered options, so the line never names one the verb refuses.
         *
         * @param aspect the aspect, or {@code null} for the keys no aspect owns
         * @return the line with the command
         */
        String changeLine(@Nullable String aspect) {
            var verb = aspect == null ? SET_VERB : aspect;
            var words = new StringBuilder(console ? "" : "pm-operator ").append(CONFIG_VERB).append(' ')
                                .append(aspect == null ? SET_VERB + " <key> <value>" : aspect);
            if (plan == null && project == null) {
                return showText(locale, CHANGE, Map.of(COMMAND, words.toString()));
            }
            if (plan != null && takes(verb, PLAN_OPTION)) {
                words.append(' ').append(PLAN_OPTION).append(' ').append(TerminalSanitizer.sanitizeLine(plan));
                return showText(locale, CHANGE, Map.of(COMMAND, words.toString()));
            }
            if (!takes(verb, PROJECT_OPTION)) {
                return showText(locale, CHANGE_AT, Map.of(COMMAND, words.toString(), LEVEL, "machine"));
            }
            words.append(' ').append(PROJECT_OPTION).append(' ');
            if (project != null) {
                words.append(TerminalSanitizer.sanitizeLine(project));
                return showText(locale, CHANGE, Map.of(COMMAND, words.toString()));
            }
            words.append("<project_id>");
            return showText(locale, CHANGE_AT, Map.of(COMMAND, words.toString(), LEVEL, PROJECT_NAME));
        }

        /**
         * @param verb   a sub-verb of {@code config}
         * @param option a level's option
         * @return whether the verb is registered and offers the option; one it reads only to refuse it is hidden
         */
        private boolean takes(String verb, String option) {
            var registered = config == null ? null : config.getSubcommands().get(verb);
            if (registered == null) {
                return false;
            }
            var found = registered.getCommandSpec().findOption(option);
            return found != null && !found.hidden();
        }
    }

    private static String showText(String locale, String name, Map<String, Object> arguments) {
        return MessageCatalogue.format(locale, "operator.config.show." + name, arguments);
    }

    /**
     * Renders the effective values as the design draws them ({@code 02-levels.adoc#origins}): one
     * block for each aspect in the order the runtime served them, then the keys no aspect owns. A
     * block is its title with the level, the rows with the setting's label, the value in words and
     * the origin in a column of its own (so it survives a copy into an issue), and the command that
     * changes it.
     *
     * @param out     the output
     * @param shown   the level that was asked for
     * @param values  the values to show
     * @param machine the machine's values by key where a row overrides the machine's, otherwise empty
     */
    private static void printValues(PrintWriter out, Shown shown, List<ConfigValueResource> values,
                        Map<String, ConfigValueResource> machine) {
        var blocks = new LinkedHashMap<String, List<ConfigValueResource>>();
        var plain = new ArrayList<ConfigValueResource>();
        for (var value : values) {
            var aspect = AspectOwnedKeys.owningAspect(value.key());
            if (aspect.isPresent()) {
                blocks.computeIfAbsent(aspect.get(), _ -> new ArrayList<>()).add(value);
            } else {
                plain.add(value);
            }
        }
        var first = true;
        for (var block : blocks.entrySet()) {
            printBlock(out, shown, block.getKey(), block.getValue(), machine, first);
            first = false;
        }
        if (!plain.isEmpty()) {
            printBlock(out, shown, null, plain, machine, first);
        }
    }

    private static void printBlock(PrintWriter out, Shown shown, @Nullable String aspect,
                        List<ConfigValueResource> values, Map<String, ConfigValueResource> machine, boolean first) {
        var locale = shown.locale();
        if (!first) {
            out.println();
        }
        out.println(showText(locale, "title_level", Map.of(
                            TITLE, aspect == null ? showText(locale, TITLE, Map.of()) : aspectTitle(locale, aspect),
                            LEVEL, shown.level())));
        out.println();
        int labelWidth = 0;
        int valueWidth = 0;
        int originWidth = 0;
        for (var value : values) {
            labelWidth = Math.max(labelWidth, AsciiOutput.cells(out, label(locale, aspect, value.key())));
            valueWidth = Math.max(valueWidth, AsciiOutput.cells(out, shownValue(locale, value)));
            originWidth = Math.max(originWidth, AsciiOutput.cells(out, levelText(locale, value.origin())));
        }
        for (var value : values) {
            var origin = levelText(locale, value.origin());
            var overrides = overridesText(locale, value, machine);
            var line = showText(locale, "row", Map.of(
                                "key", AsciiOutput.pad(out, label(locale, aspect, value.key()), labelWidth),
                                VALUE, AsciiOutput.pad(out, shownValue(locale, value), valueWidth),
                                "origin", overrides.isEmpty() ? origin : AsciiOutput.pad(out, origin, originWidth)));
            out.println(overrides.isEmpty() ? line : line + "   " + overrides);
        }
        out.println();
        out.println(shown.changeLine(aspect));
        for (var value : values) {
            if (value.origin() == ConfigOrigin.TEAM) {
                out.println(showText(locale, "team_owned", Map.of("label", label(locale, aspect, value.key()))));
            }
        }
    }

    /**
     * @param locale the interface locale
     * @param aspect an aspect's name
     * @return the aspect's title, or its name where the catalogue has none
     */
    private static String aspectTitle(String locale, String aspect) {
        var key = "operator.config.show.aspect." + aspect;
        return MessageCatalogue.hasKey(locale, key) ? MessageCatalogue.format(locale, key, Map.of()) : aspect;
    }

    /**
     * @param locale the interface locale
     * @param aspect the aspect that owns the key, or {@code null}
     * @param key    a configuration key
     * @return the setting's label: the one the catalogue holds for the key, else the one the
     *         aspect's dialogue names its field by; the key itself where no aspect owns it or the
     *         catalogue has no label for it
     */
    private static String label(String locale, @Nullable String aspect, String key) {
        var safe = TerminalSanitizer.sanitizeLine(key);
        if (aspect == null) {
            return safe;
        }
        var own = "operator.config.show.label." + key;
        if (MessageCatalogue.hasKey(locale, own)) {
            return MessageCatalogue.format(locale, own, Map.of());
        }
        var field = "onboard.field." + key.substring(key.lastIndexOf('.') + 1);
        return MessageCatalogue.hasKey(locale, field) ? MessageCatalogue.format(locale, field, Map.of()) : safe;
    }

    /**
     * @param locale the interface locale
     * @param value  a value
     * @return the value in the words the aspect's dialogue uses for it
     */
    private static String shownValue(String locale, ConfigValueResource value) {
        return renderedValue(locale, value);
    }

    /**
     * @param locale  the interface locale
     * @param value   a value
     * @param machine the machine's values by key
     * @return what the value overrides: the level, and the overridden value where it is known; empty
     *         where the value overrides nothing
     */
    private static String overridesText(String locale, ConfigValueResource value,
                        Map<String, ConfigValueResource> machine) {
        if (value.overrides() == null) {
            return "";
        }
        var level = levelText(locale, value.overrides());
        var overridden = value.overrides() == ConfigOrigin.MACHINE ? machine.get(value.key()) : null;
        if (overridden == null || overridden.origin() != ConfigOrigin.MACHINE
                            || shownValue(locale, overridden).isEmpty()) {
            return showText(locale, "overrides", Map.of("overridden", level));
        }
        return showText(locale, "overrides_value", Map.of("overridden", level, VALUE, shownValue(locale, overridden)));
    }

    /**
     * @param project the project level's id, or {@code null}
     * @param plan    the plan level's id, or {@code null}
     * @return the level a write addresses
     */
    private static ConfigOrigin writeLevel(@Nullable String project, @Nullable String plan) {
        if (plan != null) {
            return ConfigOrigin.PLAN;
        }
        if (project != null) {
            return ConfigOrigin.PROJECT;
        }
        return ConfigOrigin.MACHINE;
    }

    /**
     * @param locale the interface locale
     * @param origin a level, or {@code null}
     * @return the level's own word in the interface language
     */
    static String levelText(String locale, @Nullable ConfigOrigin origin) {
        if (origin == null) {
            return "";
        }
        var key = "operator.config.origin." + origin.wire();
        if (MessageCatalogue.hasKey(locale, key)) {
            return MessageCatalogue.format(locale, key, Map.of());
        }
        return origin.wire();
    }

    static String renderedValue(String locale, ConfigValueResource value) {
        if (value.value() == null) {
            return "";
        }
        var text = value.value() instanceof String string ? string : JsonTree.write(value.value());
        return TerminalSanitizer.sanitizeLine(renderedText(locale, text));
    }

    /**
     * @param locale the interface locale
     * @param text   a value's wire text
     * @return the catalogue's text for the value, or the value itself where the catalogue names none,
     *         so no raw wire token reaches the screen
     */
    private static String renderedText(String locale, String text) {
        for (var prefix : VALUE_TEXT_KEYS) {
            var key = prefix + text;
            if (MessageCatalogue.hasKey(locale, key)) {
                return MessageCatalogue.format(locale, key, Map.of());
            }
        }
        return text;
    }

    private static String expiryText(String locale, MachineCredentialStatus credential) {
        String text;
        if (credential.expired()) {
            var held = credential.heldPlan();
            var expired = held != null
                                ? MessageCatalogue.format(locale, "operator.settings.tokens.expired_plan",
                                Map.of("plan", TerminalSanitizer.sanitizeLine(held)))
                                : MessageCatalogue.format(locale, "operator.settings.tokens.expired_unknown",
                                Map.of());
            text = MessageCatalogue.format(locale, "operator.settings.tokens.warned", Map.of("text", expired));
        } else if (credential.expiresInDays() != null) {
            text = MessageCatalogue.format(locale, "operator.settings.tokens.expires",
                                Map.of("days", credential.expiresInDays()));
            if (credential.expiresSoon()) {
                text = MessageCatalogue.format(locale, "operator.settings.tokens.expires_soon", Map.of("text", text));
            }
        } else {
            text = MessageCatalogue.format(locale, "operator.settings.tokens.no_expiry", Map.of());
        }
        return text;
    }

    static boolean isAspectOwned(@Nullable String key) {
        return AspectOwnedKeys.isAspectOwned(key);
    }

    static String getOwningAspect(@Nullable String key) {
        return AspectOwnedKeys.owningAspect(key).orElse(CONFIG_VERB);
    }

    /**
     * @param machine whether the machine level was named
     * @param project the project level's id, or {@code null}
     * @param plan    the plan level's id, or {@code null}
     * @return whether the arguments name at most one level
     */
    private static boolean oneLevel(boolean machine, @Nullable String project, @Nullable String plan) {
        int named = (machine ? 1 : 0) + (project != null ? 1 : 0) + (plan != null ? 1 : 0);
        return named <= 1;
    }

    /**
     * Refuses a line of this verb that names two levels before the project or the plan it leaves open is
     * asked for. A level the selector would ask for or resolve counts as named.
     *
     * @param context the operator context
     * @param err     the verb's error output
     * @param parsed  the line as parsed
     * @param args    the line as typed
     * @return the exit code of the refusal, which is printed, or {@code null} where the line names at
     *         most one level or its verb takes none
     */
    static @Nullable Integer refuseTwoLevels(OperatorContext context, PrintWriter err, ParseResult parsed,
                        String[] args) {
        var verb = parsed.subcommand();
        if (verb == null || !CONFIG_VERB.equals(verb.commandSpec().name()) || !verb.hasSubcommand()) {
            return null;
        }
        var level = verb.subcommand();
        if (level.commandSpec().findOption(MACHINE_OPTION) == null) {
            return null;
        }
        boolean machine = level.matchedOptionValue(MACHINE_OPTION, Boolean.FALSE);
        var project = ProjectSelector.namesProject(args) || level.hasMatchedOption(PROJECT_OPTION);
        var plan = ProjectSelector.asksForPlan(args) || level.hasMatchedOption(PLAN_OPTION);
        if (oneLevel(machine, project ? "" : null, plan ? "" : null)) {
            return null;
        }
        return Usage.print(err, context, level.commandSpec().commandLine(),
                            MessageCatalogue.format(context.clientEnvironment().locale(), ONE_LEVEL, Map.of()));
    }

    /**
     * Prints a local refusal of a verb run as one shell command on stderr, where every refusal goes
     * ({@code 03-dialogues.adoc#refusals}), so stdout carries none of it.
     *
     * @param err  the verb's error output
     * @param line the refusal's text in the operator's locale
     * @return the exit code of a refusal
     */
    static int refuse(PrintWriter err, String line) {
        err.println(OperatorStyle.refused(line));
        err.flush();
        return PmOperator.EXIT_FAILURE;
    }

    private static int refuseAspectOwned(OperatorContext context, PrintWriter err, String locale, String key,
                        String aspect) {
        var command = MessageCatalogue.format(locale,
                            context.isConsoleActive() ? "operator.command.config_aspect"
                                                : "operator.command.pm_operator_config_aspect",
                            Map.of(ASPECT, aspect));
        RefusalRenderer.renderParts(err, locale, OperatorStyle.of(context), "operator.config.set_refused",
                            Map.of("key", key, ASPECT, aspect, COMMAND, command));
        return PmOperator.EXIT_FAILURE;
    }

    /**
     * The parts of one plain-key change that its two steps share.
     *
     * @param out       the verb's output
     * @param err       the verb's error output
     * @param locale    the interface locale
     * @param readPath  the scoped collection the revision is read from
     * @param writePath the scoped value the change addresses
     * @param key       the key the change addresses
     * @param doneLine  the line a written change prints
     * @param failedKey the catalogue key that names a refused change
     */
    record Change(PrintWriter out, PrintWriter err, String locale, String readPath, String writePath,
    String key, String doneLine, String failedKey) {
    }

    /**
     * Outcome of writing a configuration value with revision.
     */
    enum WriteOutcome {
        APPLIED,
        KEPT,
        FAILED,
        NEEDS_INPUT;

        int exitCode() {
            return switch (this) {
                case APPLIED, KEPT -> 0;
                case FAILED -> PmOperator.EXIT_FAILURE;
                case NEEDS_INPUT -> ConfigAspectRun.EXIT_MISSING_INPUT;
            };
        }
    }

    /** What a run does when another client changed the value it writes first. */
    enum AtConflict {
        /** Shows the current value and asks how to go on. */
        ASK,
        /** Shows the current value and stops: the run may not ask. */
        STOP,
        /** Shows the current value and applies the run's own once more: the line confirmed it. */
        APPLY;

        static AtConflict of(boolean noInput) {
            return noInput ? STOP : ASK;
        }
    }

    /**
     * Sends one change against the revision the value was read with, and answers a {@code conflict}
     * as the design says: the current value, then apply yours again or keep it
     * ({@code work-actions.adoc#conflict}).
     *
     * @param context  the operator context
     * @param change   the change's shared parts
     * @param deletion whether the change removes the value
     * @param value    the value to set, or {@code null} for a deletion
     * @param noInput  whether the verb stops at a conflict instead of asking
     * @return the outcome of the change attempt
     * @throws IOException on transport failure
     */
    static WriteOutcome writeWithRevision(OperatorContext context, Change change, boolean deletion,
                        @Nullable Object value, boolean noInput) throws IOException {
        return writeWithRevision(context, change, deletion, value, AtConflict.of(noInput), false);
    }

    /**
     * Sends one change as {@link #writeWithRevision(OperatorContext, Change, boolean, Object, boolean)} does,
     * in a run that may have written before it.
     *
     * @param context  the operator context
     * @param change   the change's shared parts
     * @param deletion whether the change removes the value
     * @param value    the value to set, or {@code null} for a deletion
     * @param atConflict what the run does when another client changed the value first
     * @param done     whether the run wrote something before this change
     * @return the outcome of the change attempt
     * @throws IOException on transport failure
     */
    static WriteOutcome writeWithRevision(OperatorContext context, Change change, boolean deletion,
                        @Nullable Object value, AtConflict atConflict, boolean done) throws IOException {
        long revision;
        try {
            revision = revisionOf(change.locale(), context, change.readPath(), change.key());
        } catch (OperatorRefusedException refusal) {
            RefusalRenderer.render(change.err(), context, refusal);
            return WriteOutcome.FAILED;
        }
        var response = sendChange(context, deletion, change.writePath(), value, revision);
        if (applied(context, change, response)) {
            return WriteOutcome.APPLIED;
        }
        var conflict = response.status() == 409 ? conflictOf(response.bodyText()) : null;
        if (conflict == null) {
            failed(change, new OperatorRefusedException(CONFIG_VERB, response));
            return WriteOutcome.FAILED;
        }
        if (atConflict == AtConflict.APPLY) {
            return applyOver(context, change, deletion, value, conflict);
        }
        return resolveConflict(context, change, deletion, value, atConflict == AtConflict.STOP, conflict, done);
    }

    /** @return whether the runtime took the change, which is then printed as done */
    private static boolean applied(OperatorContext context, Change change, HttpResponse response) {
        if (response.status() != 200 && response.status() != 204) {
            return false;
        }
        // A change without a line of its own is named by the run it belongs to.
        if (!change.doneLine().isBlank()) {
            change.out().println(OperatorStyle.done(change.doneLine(), OperatorStyle.of(context)));
            change.out().flush();
        }
        return true;
    }

    /**
     * Applies the change once more over the value another client wrote, which is named: the line answered the
     * conflict already ({@code --yes}). A second conflict is the runtime's refusal.
     */
    private static WriteOutcome applyOver(OperatorContext context, Change change, boolean deletion,
                        @Nullable Object value, ConfigValueResource current) throws IOException {
        change.out().println(MessageCatalogue.format(change.locale(), CONFLICT_CHANGED,
                            Map.of(VALUE, renderedValue(change.locale(), current))));
        change.out().flush();
        var again = sendChange(context, deletion, change.writePath(), value, current.revision());
        if (applied(context, change, again)) {
            return WriteOutcome.APPLIED;
        }
        failed(change, new OperatorRefusedException(CONFIG_VERB, again));
        return WriteOutcome.FAILED;
    }

    /**
     * @param locale   the operator's locale
     * @param readPath the scoped collection the value is read from
     * @param key      the key whose revision is read
     * @return the revision the value was read with, {@code 0} when the runtime serves no such value
     * @throws OperatorRefusedException when the read is refused or its body cannot be read
     * @throws IOException              on transport failure
     */
    private static long revisionOf(String locale, OperatorContext context, String readPath, String key)
                        throws IOException {
        var response = context.runtime(true).send(HttpRequest.get(readPath));
        if (response.status() != 200) {
            throw new OperatorRefusedException(CONFIG_VERB, response);
        }
        List<ConfigValueResource> values;
        try {
            values = parseValues(response.bodyText());
        } catch (IOException _) {
            throw unreadable(locale);
        }
        for (var value : values) {
            if (value.key().equals(key)) {
                return value.revision();
            }
        }
        if (!values.isEmpty()) {
            // The runtime names every key it knows: a word that is none of them is refused before it is sent.
            var typed = TerminalSanitizer.sanitizeLine(key);
            throw new OperatorRefusedException(CommandWords.here(context, MessageCatalogue.format(locale,
                                "operator.config.show.unknown", Map.of("key", typed)), List.of(typed)));
        }
        return 0;
    }

    private static HttpResponse sendChange(OperatorContext context, boolean deletion, String writePath,
                        @Nullable Object value, long revision) throws IOException {
        var body = deletion ? ConfigValueChange.deletion(revision).toJson()
                            : new ConfigValueChange(value, revision).toJson();
        return context.runtime(true).send(HttpRequest.json(deletion ? "DELETE" : "PUT", writePath, body));
    }

    private static WriteOutcome resolveConflict(OperatorContext context, Change change, boolean deletion,
                        @Nullable Object value, boolean noInput, ConfigValueResource current, boolean done)
                        throws IOException {
        var currentConflict = current;
        var targetRevision = current.revision();
        while (true) {
            var rendered = renderedValue(change.locale(), currentConflict);
            if (noInput) {
                // The --no-input stop prints the state and the option that answers it on stdout,
                // as `plan settings` does (01-commands.adoc#direct-verbs).
                change.out().println(MessageCatalogue.format(change.locale(), CONFLICT_CHANGED,
                                    Map.of(VALUE, rendered)));
                change.out().println(MessageCatalogue.format(change.locale(), "common.conflict.no_input",
                                    Map.of(VALUE, rendered)));
                change.out().flush();
                return WriteOutcome.NEEDS_INPUT;
            }
            // A change another client overtook is refused: its line goes to stderr, not stdout.
            change.out().flush();
            change.err().println(MessageCatalogue.format(change.locale(), CONFLICT_CHANGED,
                                Map.of(VALUE, rendered)));
            change.err().flush();
            if (!context.isInteractiveTerminal()) {
                change.err().println(MessageCatalogue.format(change.locale(), NO_SETTING, Map.of()));
                change.err().flush();
                return WriteOutcome.NEEDS_INPUT;
            }
            if (!applyAgain(context, change.out(), change.locale(), done)) {
                change.out().println(MessageCatalogue.format(change.locale(), NO_SETTING, Map.of()));
                change.out().flush();
                return WriteOutcome.KEPT;
            }
            var retry = sendChange(context, deletion, change.writePath(), value, targetRevision);
            if (applied(context, change, retry)) {
                return WriteOutcome.APPLIED;
            }
            if (retry.status() == 409) {
                var next = conflictOf(retry.bodyText());
                if (next != null) {
                    currentConflict = next;
                    targetRevision = next.revision();
                    continue;
                }
            }
            failed(change, new OperatorRefusedException(CONFIG_VERB, retry));
            return WriteOutcome.FAILED;
        }
    }

    /**
     * Prints the change's own failure line on stderr, naming its key and the refusal's text in the
     * operator's locale as the cause.
     *
     * @param change  the refused change
     * @param refusal the refusal of the runtime's answer
     * @return the exit code of a refusal
     */
    static int failed(Change change, OperatorRefusedException refusal) {
        change.err().println(MessageCatalogue.format(change.locale(), change.failedKey(),
                            Map.of(KEY, change.key(), REASON, refusal.message(change.locale()))));
        change.err().flush();
        return refusal.exitCode();
    }

    /**
     * Asks how a conflict goes on, as the plan settings dialogue asks it: {@code Enter} applies the
     * operator's value again, the keep key of the catalogue keeps the current value, and any other answer
     * is asked again, so a typo never overwrites another client's value.
     *
     * @throws StartPrompt.StartLeftException when the question was left, which keeps the current value too
     */
    static boolean applyAgain(OperatorContext context, PrintWriter out, String locale) throws IOException {
        return applyAgain(context, out, locale, false);
    }

    /**
     * Asks how a conflict goes on in a run that may have written before it.
     *
     * @param done whether the run wrote something before this conflict: leaving then says only that it was left
     * @throws StartPrompt.StartLeftException when the question was left, which keeps the current value too
     */
    static boolean applyAgain(OperatorContext context, PrintWriter out, String locale, boolean done)
                        throws IOException {
        try (var lease = context.openTerminal()) {
            return PromptKeys.BY_ENTER.equals(StartPrompt.on(context, out, lease.terminal(), locale).askOnce(
                                PromptKeys.of(locale)
                                                    .enter(MessageCatalogue.format(locale, "common.conflict.apply_again", Map.of()))
                                                    .key(MessageCatalogue.format(locale, KEEP_CURRENT, Map.of()),
                                                                        MessageCatalogue.format(locale, "common.conflict.keep", Map.of())),
                                "operator.dialogue.label.machine_settings",
                                MessageCatalogue.format(locale, "operator.actions.settings.explain_conflict", Map.of()),
                                done));
        }
    }

    /**
     * @param body a {@code 409} answer
     * @return the current value it names, or {@code null} when the refusal is not a conflict
     */
    private static @Nullable ConfigValueResource conflictOf(String body) {
        try {
            var map = JsonTree.asObject(JsonTree.parse(body));
            if (map == null || !CONFLICT.equals(JsonTree.string(map, ERROR))) {
                return null;
            }
            return ConfigValueResource.fromMap(map);
        } catch (IOException _) {
            return null;
        }
    }

    @Command(name = "show", description = "Shows effective configuration values.")
    @OperatorVerb
    static final class ShowCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", arity = "0..1", description = "Key or aspect name")
        @Nullable
        String key;

        @Option(names = "--machine", description = "The effective values without a project or a plan (the default)")
        boolean machine;

        @Option(names = "--project", description = "Show what holds in this project, by its id as `projects` shows it")
        @Nullable
        String project;

        @Option(names = "--plan", description = "Show what holds in this plan, by its id as `plans` shows it")
        @Nullable
        String plan;

        ShowCommand(OperatorContext context) {
            this.context = context;
        }

        /**
         * The machine's values, read only where a value of a project or a plan overrides the
         * machine's: the row then names the value it replaces, as the design draws it. The runtime
         * reports the overridden level alone, so a read that fails leaves the level without a value:
         * the values of the level that was asked for are read already, and are printed in any case.
         *
         * @param selected the values to show
         * @return the machine's values by key, or none where nothing overrides the machine's or the
         *         read failed, be it the transport, the status or the body
         */
        private Map<String, ConfigValueResource> machineValues(List<ConfigValueResource> selected) {
            if ((project == null && plan == null)
                                || selected.stream().noneMatch(value -> value.overrides() == ConfigOrigin.MACHINE)) {
                return Map.of();
            }
            try {
                var response = context.runtime(true).send(HttpRequest.get(CONFIG_PATH));
                if (response.status() != 200) {
                    return Map.of();
                }
                var byKey = new HashMap<String, ConfigValueResource>();
                ConfigCommand.parseValues(response.bodyText()).forEach(value -> byKey.put(value.key(), value));
                return byKey;
            } catch (IOException _) {
                return Map.of();
            }
        }

        @Override
        public Integer call() throws IOException {
            var locale = context.clientEnvironment().locale();
            var out = spec.commandLine().getOut();
            if (!oneLevel(machine, project, plan)) {
                throw Usage.refuse(spec, locale, ONE_LEVEL, Map.of());
            }
            var path = OperatorUrlUtil.appendScope(CONFIG_PATH, project, plan);
            var response = context.runtime(true).send(HttpRequest.get(path));
            if (response.status() != 200) {
                throw new OperatorRefusedException(CONFIG_VERB, response);
            }
            List<ConfigValueResource> values;
            try {
                values = ConfigCommand.parseValues(response.bodyText());
            } catch (IOException _) {
                throw unreadable(locale);
            }
            var selected = ConfigCommand.select(values, key);
            if (selected.isEmpty()) {
                var typed = Objects.toString(key, "");
                return refuse(spec.commandLine().getErr(), CommandWords.here(context, MessageCatalogue.format(locale,
                                    "operator.config.show.unknown", Map.of("key", typed)), List.of(typed)));
            }
            ConfigCommand.printValues(out, new Shown(locale, project, plan, context.isConsoleActive(),
                                spec.commandLine().getParent()), selected, machineValues(selected));
            out.flush();
            return 0;
        }
    }

    @Command(name = "check", description = "Checks the team configuration of a checkout.")
    @OperatorVerb
    static final class CheckCommand implements Callable<Integer> {
        static final String CHECK_PATH = CONFIG_PATH + "/check";

        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", arity = "0..1", description = "Checkout root (the working directory without one)")
        @Nullable
        String root;

        @Option(names = "--json", descriptionKey = "operator.json.option.check")
        boolean json;

        CheckCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() {
            var locale = context.clientEnvironment().locale();
            var out = spec.commandLine().getOut();
            var err = spec.commandLine().getErr();
            Path resolved;
            try {
                resolved = root == null || root.isBlank() ? context.workingDirectory()
                                    : Path.of(root).toAbsolutePath().normalize();
            } catch (InvalidPathException _) {
                return cannotRun(err, MessageCatalogue.format(locale,
                                    "operator.config.check.root_unreadable", Map.of("root", root)));
            }
            if (!Files.isDirectory(resolved) || !Files.isReadable(resolved)) {
                return cannotRun(err, MessageCatalogue.format(locale,
                                    "operator.config.check.root_unreadable", Map.of("root", resolved.toString())));
            }
            var response = send(resolved, locale, err);
            if (response == null) {
                return 2;
            }
            if (response.status() != 200) {
                return cannotRun(err, MessageCatalogue.format(locale, CHECK_UNREADABLE,
                                    Map.of(REASON, "HTTP " + response.status())));
            }
            ConfigCheckResult result;
            try {
                result = ConfigCheckResult.fromJson(response.bodyText());
            } catch (IOException e) {
                return cannotRun(err, MessageCatalogue.format(locale, CHECK_UNREADABLE,
                                    Map.of(REASON, Objects.toString(e.getMessage(), "unreadable body"))));
            }
            if (json) {
                out.println(response.bodyText().strip());
                out.flush();
            } else {
                print(out, locale, resolved, result);
                out.flush();
            }
            return result.findings().isEmpty() ? 0 : 1;
        }

        private @Nullable HttpResponse send(Path resolved, String locale, PrintWriter err) {
            try {
                return context.runtime(true).send(HttpRequest.json("POST", CHECK_PATH,
                                    new ConfigCheckRequest(resolved.toString()).toJson()));
            } catch (IOException e) {
                err.println(OperatorStyle.refused(MessageCatalogue.format(locale, CHECK_UNREADABLE,
                                    Map.of(REASON, Objects.toString(e.getMessage(),
                                                        MessageCatalogue.format(locale,
                                                                            "operator.config.check.runtime_unreachable",
                                                                            Map.of()))))));
                err.flush();
                return null;
            }
        }

        private static int cannotRun(PrintWriter err, String message) {
            err.println(OperatorStyle.refused(message));
            err.flush();
            return 2;
        }

        private static void print(PrintWriter out, String locale, Path root, ConfigCheckResult result) {
            if (result.findings().isEmpty()) {
                out.println(MessageCatalogue.format(locale, "operator.config.check.valid",
                                    Map.of("root", root.toString())));
                return;
            }
            var sorted = new ArrayList<>(result.findings());
            sorted.sort(Comparator.comparingInt(finding -> rank(finding.classification())));
            for (var finding : sorted) {
                out.println(MessageCatalogue.format(locale, "operator.config.check.row", Map.of(
                                    "file", TerminalSanitizer.sanitizeLine(finding.file()),
                                    "locator", TerminalSanitizer.sanitizeLine(locator(finding)),
                                    REASON, TerminalSanitizer.sanitizeLine(finding.reason()),
                                    "class", finding.classification().wire())));
            }
            out.println(MessageCatalogue.format(locale, "operator.config.check.count", Map.of(
                                "refuse_lifecycle", count(result, ConfigFindingClass.REFUSE_LIFECYCLE),
                                "refuse_use", count(result, ConfigFindingClass.REFUSE_USE),
                                "degrade", count(result, ConfigFindingClass.DEGRADE))));
        }

        private static String locator(ConfigCheckFinding finding) {
            var pointer = finding.pointer();
            if (pointer != null) {
                return pointer;
            }
            return finding.line() != null ? finding.line().toString() : "";
        }

        private static int rank(ConfigFindingClass classification) {
            return switch (classification) {
                case REFUSE_LIFECYCLE -> 0;
                case REFUSE_USE -> 1;
                case DEGRADE -> 2;
            };
        }

        private static long count(ConfigCheckResult result, ConfigFindingClass classification) {
            return result.findings().stream().filter(f -> f.classification() == classification).count();
        }
    }

    @Command(name = "set", description = "Sets one configuration key at one level.")
    @OperatorVerb
    static final class SetCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = HelpTexts.CONFIG_KEY)
        String key = "";

        @Parameters(index = "1", description = "Value to set")
        String value = "";

        @Option(names = "--machine", description = "Write at the machine level (the default)")
        boolean machine;

        @Option(names = "--project", description = "Write at this project's level")
        @Nullable
        String project;

        @Option(names = "--plan", description = "Write at this plan's level")
        @Nullable
        String plan;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT_CONFLICT)
        boolean noInput;

        SetCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            if (!oneLevel(machine, project, plan)) {
                throw Usage.refuse(spec, context.locale(), ONE_LEVEL, Map.of());
            }
            context.gate().verify();
            var locale = context.clientEnvironment().locale();
            var out = spec.commandLine().getOut();
            var err = spec.commandLine().getErr();
            if (isAspectOwned(key)) {
                return refuseAspectOwned(context, err, locale, key, getOwningAspect(key));
            }
            if (plan != null && plan.isBlank()) {
                return blankPlan(context, err);
            }
            var done = MessageCatalogue.format(locale, "operator.config.set_done",
                                doneArguments(key, value, project, plan));
            var change = new Change(out, err, locale,
                                OperatorUrlUtil.appendScope(CONFIG_PATH, project, plan),
                                OperatorUrlUtil.appendScope(levelPath(), project, plan), key, done,
                                "operator.config.set_failed");
            return writeWithRevision(context, change, false, value, noInput).exitCode();
        }

        private String levelPath() {
            return CONFIG_PATH + "/" + writeLevel(project, plan).wire() + "/" + OperatorUrlUtil.encodePathSegment(key);
        }
    }

    /** What the result of a write says: the key, its value and the level below the machine it was written at. */
    private static Map<String, Object> doneArguments(String key, String value, @Nullable String project,
                        @Nullable String plan) {
        var name = plan != null ? plan : project;
        return Map.of("key", key, VALUE, value, LEVEL, writeLevel(project, plan).wire(), "name",
                            name == null ? "" : TerminalSanitizer.sanitizeLine(name));
    }

    @Command(name = "unset", description = "Unsets a configuration key.")
    @OperatorVerb
    static final class UnsetCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = HelpTexts.CONFIG_KEY)
        String key = "";

        @Option(names = "--machine", description = "Remove the machine level's value (the default)")
        boolean machine;

        @Option(names = "--project", description = "Remove this project's value")
        @Nullable
        String project;

        @Option(names = "--plan", description = "Remove this plan's value")
        @Nullable
        String plan;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT_CONFLICT)
        boolean noInput;

        UnsetCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            if (!oneLevel(machine, project, plan)) {
                throw Usage.refuse(spec, context.locale(), ONE_LEVEL, Map.of());
            }
            context.gate().verify();
            var locale = context.clientEnvironment().locale();
            var out = spec.commandLine().getOut();
            var err = spec.commandLine().getErr();
            if (isAspectOwned(key)) {
                return refuseAspectOwned(context, err, locale, key, getOwningAspect(key));
            }
            if (plan != null && plan.isBlank()) {
                return blankPlan(context, err);
            }
            var done = MessageCatalogue.format(locale, "operator.config.unset_done",
                                doneArguments(key, "", project, plan));
            var change = new Change(out, err, locale,
                                OperatorUrlUtil.appendScope(CONFIG_PATH, project, plan),
                                OperatorUrlUtil.appendScope(levelPath(), project, plan), key, done,
                                "operator.config.unset_failed");
            return writeWithRevision(context, change, true, null, noInput).exitCode();
        }

        private String levelPath() {
            return CONFIG_PATH + "/" + writeLevel(project, plan).wire() + "/" + OperatorUrlUtil.encodePathSegment(key);
        }
    }

    @Command(name = "language", description = "Configures interface and model language.")
    @OperatorVerb
    static final class LanguageCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--interface", description = "Language of the interface: en or de")
        @Nullable
        String interfaceLocale;

        @Option(names = "--model", description = "Language of the texts the models write: same, or a locale such as en or de")
        @Nullable
        String modelLocale;

        @Option(names = "--project", description = "The project whose own level is shown and changed")
        @Nullable
        String project;

        @Mixin
        CommonAnswers common = new CommonAnswers();

        LanguageCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var facts = new LinkedHashMap<String, String>();
            if (interfaceLocale != null) facts.put("interface", interfaceLocale);
            if (modelLocale != null) facts.put("model", modelLocale);
            return ConfigAspectRun.run(context, spec.commandLine().getOut(), spec.commandLine().getErr(), LANGUAGE,
                                project, common.answers(facts, false, noInput).offering(spec));
        }
    }

    @Command(name = "harnesses", description = "Configures coding agent harnesses.")
    @OperatorVerb
    static final class HarnessesCommand implements Callable<Integer>, ChecksItsLine {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--add", description = "Harness to add: claude, opencode, codex or antigravity")
        @Nullable
        List<String> add;

        @Option(names = "--remove", description = "Harness to remove, by its id as `config harnesses` lists it")
        @Nullable
        List<String> remove;

        @Option(names = "--default", description = "Harness new work starts with, by its id as `config harnesses` lists it")
        @Nullable
        String defaultHarness;

        @Option(names = "--no-icons", description = "Disable harness icon fetching")
        boolean noIcons;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = {"-y", "--yes"}, description = "Confirm the displayed change")
        boolean yes;

        @Option(names = "--consent", description = "Consent for this run only: the kind the stopped run names, such as scan_harnesses")
        @Nullable
        List<String> consent;

        // Read only to refuse it in words: the aspect has the machine level alone, so the help does not offer it.
        @Option(names = "--project", hidden = true, description = "Refused: this aspect has the machine level only")
        @Nullable
        String project;

        HarnessesCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public void refuseTheLine() {
            if (project != null) {
                throw noProjectLevel(context, spec, HARNESSES);
            }
        }

        @Override
        public Integer call() throws IOException {
            refuseTheLine();
            context.gate().verify();
            var facts = new LinkedHashMap<String, String>();
            if (add != null && !add.isEmpty()) {
                facts.put("add", String.join(",", add));
            }
            if (remove != null && !remove.isEmpty()) {
                facts.put("remove", String.join(",", remove));
            }
            if (defaultHarness != null) facts.put("default", defaultHarness);
            var answers = new ConfigAspectRun.Answers(facts,
                                consent != null ? consent : List.of(), noIcons, false, yes, noInput).offering(spec);
            return ConfigAspectRun.run(context, spec.commandLine().getOut(), spec.commandLine().getErr(), HARNESSES,
                                answers);
        }
    }

    @Command(name = "models", description = "Configures allowed models.")
    @OperatorVerb
    static final class ModelsCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--allow", description = "Model to allow, as <harness>:<model>, as `config models` lists them")
        @Nullable
        List<String> allow;

        @Option(names = "--no-advice", description = "Decline model advice")
        boolean noAdvice;

        @Option(names = "--project", description = "The project whose own level is shown and changed")
        @Nullable
        String project;

        @Mixin
        CommonAnswers common = new CommonAnswers();

        ModelsCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var facts = new LinkedHashMap<String, String>();
            if (allow != null && !allow.isEmpty()) {
                facts.put("allow", String.join(",", allow));
            }
            var answers = common.answers(facts, noAdvice, noInput).offering(spec);
            return ConfigAspectRun.run(context, spec.commandLine().getOut(), spec.commandLine().getErr(), MODELS,
                                project, answers);
        }
    }

    @Command(name = "roles", description = "Configures role assignments.")
    @OperatorVerb
    static final class RolesCommand implements Callable<Integer>, ChecksItsLine {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--defaults", description = "Reset to default role assignments")
        boolean defaults;

        @Option(names = "--plan", description = "The plan whose own settings are shown and changed")
        @Nullable
        String plan;

        @Option(names = "--project", description = "The project whose own level is shown and changed")
        @Nullable
        String project;

        @Option(names = "--set", description = "Assign a role, as <role>=<harness>:<model>[:<effort>]")
        @Nullable
        List<String> set;

        @Option(names = "--reset", description = "Reset specific role")
        @Nullable
        String reset;

        @Option(names = "--reset-all", description = "Reset all roles")
        boolean resetAll;

        @Mixin
        CommonAnswers common = new CommonAnswers();

        RolesCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public void refuseTheLine() {
            refuseBesidePlan(context, spec, plan, project != null, defaults, set != null, reset != null, resetAll,
                                common.given());
        }

        @Override
        public Integer call() throws IOException {
            refuseTheLine();
            context.gate().verify();
            var out = spec.commandLine().getOut();
            if (plan != null) {
                if (plan.isBlank()) {
                    return blankPlan(context, spec.commandLine().getErr());
                }
                return PlanSettingsDialogue.run(context, ActionSupport.prompt(context, spec, noInput), plan, ROLES);
            }
            var facts = new LinkedHashMap<String, String>();
            if (defaults) facts.put("defaults", "true");
            if (set != null && !set.isEmpty()) facts.put("set", String.join(",", set));
            if (reset != null) facts.put("reset", reset);
            if (resetAll) facts.put("reset_all", "true");
            return ConfigAspectRun.run(context, out, spec.commandLine().getErr(), ROLES, project,
                                common.answers(facts, false, noInput).offering(spec));
        }
    }

    @Command(name = "credentials", description = "Configures credential storage.")
    @OperatorVerb
    static final class CredentialsCommand implements Callable<Integer>, ChecksItsLine {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--store", converter = ClosedSet.Stores.class, completionCandidates = ClosedSet.Stores.class,
                            description = "Credential store type: os or file")
        @Nullable
        String store;

        // Read only to refuse it in words: the aspect has the machine level alone, so the help does not offer it.
        @Option(names = "--project", hidden = true, description = "Refused: this aspect has the machine level only")
        @Nullable
        String project;

        @Mixin
        CommonAnswers common = new CommonAnswers();

        CredentialsCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public void refuseTheLine() {
            if (project != null) {
                throw noProjectLevel(context, spec, CREDENTIALS);
            }
        }

        @Override
        public Integer call() throws IOException {
            refuseTheLine();
            context.gate().verify();
            var facts = new LinkedHashMap<String, String>();
            if (store != null) facts.put("current", store);
            return ConfigAspectRun.run(context, spec.commandLine().getOut(), spec.commandLine().getErr(), CREDENTIALS,
                                common.answers(facts, false, noInput).offering(spec));
        }
    }

    @Command(name = "providers", description = "Configures external providers.")
    @OperatorVerb
    static final class ProvidersCommand implements Callable<Integer>, ChecksItsLine {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--plan", description = "The plan whose own settings are shown and changed")
        @Nullable
        String plan;

        @Option(names = "--use", description = "Provider to use, by its id as `config providers` lists it")
        @Nullable
        List<String> use;

        @Option(names = "--without", description = "Provider to leave out, by its id as `config providers` lists it")
        @Nullable
        List<String> without;

        @Option(names = "--verify", description = "Verify recorded providers")
        boolean verify;

        @Option(names = "--project", description = "The project whose own level is shown and changed")
        @Nullable
        String project;

        @Mixin
        CommonAnswers common = new CommonAnswers();

        ProvidersCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public void refuseTheLine() {
            refuseBesidePlan(context, spec, plan, project != null, use != null, without != null, verify,
                                common.given());
        }

        @Override
        public Integer call() throws IOException {
            refuseTheLine();
            context.gate().verify();
            var out = spec.commandLine().getOut();
            if (plan != null) {
                if (plan.isBlank()) {
                    return blankPlan(context, spec.commandLine().getErr());
                }
                return PlanSettingsDialogue.run(context, ActionSupport.prompt(context, spec, noInput), plan, PROVIDERS);
            }
            var facts = new LinkedHashMap<String, String>();
            if (use != null && !use.isEmpty()) facts.put("use", String.join(",", use));
            if (without != null && !without.isEmpty()) facts.put("without", String.join(",", without));
            if (verify) facts.put("verify", "true");
            return ConfigAspectRun.run(context, out, spec.commandLine().getErr(), PROVIDERS, project,
                                common.answers(facts, false, noInput).offering(spec));
        }
    }

    @Command(name = "plan-defaults", description = "Configures plan execution defaults.")
    @OperatorVerb
    static final class PlanDefaultsCommand implements Callable<Integer>, ChecksItsLine {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--plan", description = "The plan whose own settings are shown and changed")
        @Nullable
        String plan;

        @Option(names = "--project", description = "The project whose own level is shown and changed")
        @Nullable
        String project;

        @Option(names = "--landing", description = "Default landing method: pull-request, main, files")
        @Nullable
        String landing;

        @Option(names = "--method", description = "Default method: test-first, tests-after")
        @Nullable
        String method;

        @Option(names = "--asking", description = "Asking frequency: every-phase, key-points, questions-only")
        @Nullable
        String asking;

        @Option(names = "--posture", description = "Verification posture: minimal, standard, full, unset")
        @Nullable
        String posture;

        @Mixin
        CommonAnswers common = new CommonAnswers();

        PlanDefaultsCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public void refuseTheLine() {
            refuseBesidePlan(context, spec, plan, project != null, landing != null, method != null, asking != null,
                                posture != null, common.given());
        }

        @Override
        public Integer call() throws IOException {
            refuseTheLine();
            context.gate().verify();
            var out = spec.commandLine().getOut();
            if (plan != null) {
                if (plan.isBlank()) {
                    return blankPlan(context, spec.commandLine().getErr());
                }
                return PlanSettingsDialogue.run(context, ActionSupport.prompt(context, spec, noInput), plan, PLAN_DEFAULTS);
            }
            var facts = new LinkedHashMap<String, String>();
            if (landing != null) facts.put("landing", landing);
            if (method != null) facts.put("method", method);
            if (asking != null) facts.put("asking", asking);
            if (posture != null) facts.put("posture", posture);
            var answers = common.answers(facts, false, noInput).offering(spec);
            return ConfigAspectRun.run(context, out, spec.commandLine().getErr(), PLAN_DEFAULTS, project,
                                answers);
        }
    }

    /**
     * Refuses {@code --project} on an aspect whose only level is the machine, with the usage exit code.
     *
     * @param context the operator context
     * @param spec    the refusing verb
     * @param aspect  the aspect's verb name
     * @return the usage error to throw
     */
    private static CommandLine.ParameterException noProjectLevel(OperatorContext context, CommandSpec spec,
                        String aspect) {
        return Usage.refuse(spec, context.clientEnvironment().locale(), "operator.config.aspect_no_project_level",
                            Map.of(ASPECT, aspect));
    }

    @Command(name = "consents", description = "Lists the remembered consents to withdraw one.")
    @OperatorVerb
    static final class ConsentsCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--withdraw", description = "Withdraw the remembered consent of this kind, as `config consents` lists it")
        @Nullable
        String withdraw;

        @Option(names = {"-y", "--yes"}, description = "Withdraw without the confirmation")
        boolean yes;

        ConsentsCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            if (withdraw != null && withdraw.isBlank()) {
                throw Usage.refuse(spec, context.locale(), "operator.consents.withdraw_blank", Map.of());
            }
            context.gate().verify();
            var out = spec.commandLine().getOut();
            var locale = context.clientEnvironment().locale();
            var settings = new ConfigCommand(context).readSettings();
            var consents = settings.consents();
            if (consents.isEmpty() && withdraw != null) {
                return withdrawByKind(out, locale, consents, withdraw.strip());
            }
            if (consents.isEmpty()) {
                out.println(MessageCatalogue.format(locale, CONSENTS_NONE, Map.of()));
                out.flush();
                return 0;
            }
            printConsents(out, locale, consents);
            if (withdraw != null) {
                return withdrawByKind(out, locale, consents, withdraw.strip());
            }
            if (context.isInteractiveTerminal() && !noInput) {
                interact(out, locale, settings);
            }
            out.flush();
            return 0;
        }

        private void printConsents(PrintWriter out, String locale, List<ConsentRecord> consents) {
            out.println(OperatorStyle.of(context).paint(Style.Role.PLACE,
                                MessageCatalogue.format(locale, "operator.consents.title", Map.of())));
            printRows(out, locale, consents);
        }

        private void printRows(PrintWriter out, String locale, List<ConsentRecord> consents) {
            // The title is a column as wide as its longest cell, so every kind starts at one position.
            var titles = consents.stream().map(consent -> consentTitle(locale, consent)).toList();
            int titleWidth = PrintedColumns.width(out, titles);
            int idx = 0;
            for (var consent : consents) {
                var title = AsciiOutput.pad(out, titles.get(idx++), titleWidth);
                out.println(MessageCatalogue.format(locale, "operator.consents.row", Map.of(
                                    INDEX, idx, TITLE, title, "kind", TerminalSanitizer.sanitizeLine(consent.kind()))));
                out.println(detailLine(locale, consent) + (consent.scripts().isEmpty() ? ""
                                    : "   " + MessageCatalogue.format(locale, "operator.consents.lists_scripts",
                                    Map.of(INDEX, idx))));
            }
        }

        /**
         * @param locale  the interface locale
         * @param consent a remembered consent
         * @return the line below its title: the project of a kind that belongs to a project, the number
         *         of scripts where the record names one, when it was given and where
         */
        private String detailLine(String locale, ConsentRecord consent) {
            var arguments = new HashMap<String, Object>();
            arguments.put("when", grantedAt(consent, locale));
            arguments.put("where", consent.channel() != null
                                ? TerminalSanitizer.sanitizeLine(consent.channel())
                                : MessageCatalogue.format(locale, "operator.consents.channel_terminal", Map.of()));
            var project = consent.project();
            if (project == null) {
                return MessageCatalogue.format(locale, "operator.consents.row_detail", arguments);
            }
            arguments.put(PROJECT_NAME, TerminalSanitizer.sanitizeLine(project));
            var scripts = consent.scriptCount();
            if (scripts == null) {
                return MessageCatalogue.format(locale, "operator.consents.row_detail_project", arguments);
            }
            arguments.put(COUNT, scripts);
            return MessageCatalogue.format(locale, "operator.consents.row_detail_scripts", arguments);
        }

        /**
         * @param locale  the interface locale
         * @param consent a remembered consent
         * @return its kind's title, with the project of a kind that names one, or the wire name of a kind
         *         this client does not know
         */
        private static String consentTitle(String locale, ConsentRecord consent) {
            var key = consent.titleKey();
            if (key == null) {
                return TerminalSanitizer.sanitizeLine(consent.kind());
            }
            var project = consent.project();
            // A title that needs a project the consent does not name is no title: the wire name stands.
            return MessageCatalogue.formatIfComplete(locale, key,
                                project != null ? Map.of(PROJECT_NAME, TerminalSanitizer.sanitizeLine(project)) : Map.of())
                                .orElseGet(() -> TerminalSanitizer.sanitizeLine(consent.kind()));
        }

        private String grantedAt(ConsentRecord consent, String locale) {
            var moment = StatusCommand.formatMoment(locale, consent.grantedAt(), context.clock());
            return moment == null ? "" : TerminalSanitizer.sanitizeLine(moment);
        }

        /**
         * Withdraws the consent of a kind ({@code --withdraw <kind>}). A kind is remembered once per
         * project, so several entries can carry it: the withdrawal is the one entry's, never the
         * kind's, and with several the operator says which.
         *
         * @param out      the output
         * @param locale   the interface locale
         * @param consents the remembered consents
         * @param kind     the kind the operator named
         * @return the exit code
         * @throws IOException on I/O error
         */
        private int withdrawByKind(PrintWriter out, String locale, List<ConsentRecord> consents, String kind)
                            throws IOException {
            // The name as it is remembered wins; another case names a consent only where it fits one name
            // alone. A kind remembered for several projects is several entries: one of them is withdrawn.
            var ofTheKind = consents.stream().filter(consent -> consent.kind().equals(kind)).toList();
            var inAnotherCase = consents.stream().filter(consent -> consent.kind().equalsIgnoreCase(kind)).toList();
            if (ofTheKind.isEmpty() && inAnotherCase.stream().map(ConsentRecord::kind).distinct().count() == 1) {
                ofTheKind = inAnotherCase;
            }
            if (ofTheKind.isEmpty()) {
                out.flush();
                return refuseTheKind(locale, kind, inAnotherCase);
            }
            if (ofTheKind.size() == 1) {
                return withdraw(out, locale, ofTheKind.getFirst());
            }
            if (noInput) {
                // Nothing may be asked, and no option of the verb says which entry is meant: the run
                // stops at the choice, with the entries it is among (03-dialogues.adoc#no-input).
                printChoice(out, locale, ofTheKind, kind);
                out.println(MessageCatalogue.format(locale, CONSENTS_NEEDS_CHOICE, Map.of()));
                out.flush();
                return StartPrompt.EXIT_NOT_FINISHED;
            }
            return withdraw(out, locale, chooseAmong(out, locale, ofTheKind, kind));
        }

        /**
         * The kinds are the runtime's, and a client may not know one: a word is no usage error, and that
         * it names no remembered consent, or several names that differ in case alone, is a state.
         *
         * @param locale        the interface locale
         * @param kind          the kind the operator named
         * @param inAnotherCase the consents whose kind is the word in another case, of several names or none
         * @return the exit code
         */
        private int refuseTheKind(String locale, String kind, List<ConsentRecord> inAnotherCase) {
            var kinds = inAnotherCase.stream().map(ConsentRecord::kind).distinct()
                                .map(TerminalSanitizer::sanitizeLine).toList();
            return refuse(spec.commandLine().getErr(), MessageCatalogue.format(locale, kinds.isEmpty()
                                                    ? "operator.consents.not_remembered" : "operator.consents.ambiguous",
                                Map.of("kind", TerminalSanitizer.sanitizeLine(kind), "kinds", String.join(", ", kinds))));
        }

        /**
         * Asks which of several entries of one kind is meant, by its number among them.
         *
         * @param out       the output
         * @param locale    the interface locale
         * @param ofTheKind the entries of the kind, more than one
         * @param kind      the kind the operator named
         * @return the entry chosen
         * @throws IOException                    on I/O error
         * @throws StartPrompt.StartLeftException when the question was left: nothing is withdrawn, and
         *                                        the run ends as one that was not finished
         */
        private ConsentRecord chooseAmong(PrintWriter out, String locale, List<ConsentRecord> ofTheKind,
                            String kind) throws IOException {
            printChoice(out, locale, ofTheKind, kind);
            try (var lease = context.openTerminal()) {
                var keys = PromptKeys.of(locale).numbers(ofTheKind.size(),
                                    MessageCatalogue.format(locale, "operator.consents.withdraw_prompt", Map.of()));
                explainEach(keys, locale, ofTheKind);
                var answer = StartPrompt.on(context, out, lease.terminal(), locale).askOnce(keys, CONSENTS_LABEL,
                                    MessageCatalogue.format(locale, "operator.consents.explain_withdraw", Map.of()));
                return ofTheKind.get(Integer.parseInt(answer) - 1);
            }
        }

        /** {@code ?n}: the whole of one consent, with each script it covers, its arguments and its digest. */
        private void explainEach(PromptKeys keys, String locale, List<ConsentRecord> consents) {
            keys.explainingItems(number -> number > consents.size()
                                ? MessageCatalogue.format(locale, "operator.dialogue.not_offered",
                                Map.of("input", "?" + number, "offered", keys.offered()))
                                : explained(locale, number, consents.get(number - 1)));
        }

        private String explained(String locale, int number, ConsentRecord consent) {
            var lines = new ArrayList<String>();
            lines.add(number + ") " + consentTitle(locale, consent));
            lines.add(detailLine(locale, consent).stripLeading());
            for (var script : consent.scripts()) {
                lines.add(TerminalSanitizer.sanitizeLine(script.command()));
                lines.add("  SHA-256 " + TerminalSanitizer.sanitizeLine(script.sha256()));
            }
            return String.join("\n", lines);
        }

        private void printChoice(PrintWriter out, String locale, List<ConsentRecord> ofTheKind, String kind) {
            out.println();
            out.println(MessageCatalogue.format(locale, "operator.consents.which",
                                Map.of(COUNT, ofTheKind.size(), "kind", TerminalSanitizer.sanitizeLine(kind))));
            printRows(out, locale, ofTheKind);
            out.flush();
        }

        /** Whether a consent was withdrawn in this run: leaving the list then owes nothing. */
        private boolean withdrawn;

        /**
         * Withdraws one entry, by the id the runtime names it by
         * ({@code DELETE /api/v1/machine/consents/{consent_id}}): the same kind remembered for another
         * project stays. An entry the runtime names no id for cannot be addressed and is refused here,
         * and so is one whose id fills no path segment of its own ({@link MachineApiPaths#isConsentId}).
         *
         * @param out     the output
         * @param locale  the interface locale
         * @param consent the entry
         * @return the exit code
         * @throws IOException on I/O error
         */
        private int withdraw(PrintWriter out, String locale, ConsentRecord consent) throws IOException {
            var id = consent.consentId();
            if (id == null || !MachineApiPaths.isConsentId(id)) {
                out.flush();
                return refuse(spec.commandLine().getErr(), MessageCatalogue.format(locale, NO_CONSENT_ID, Map.of()));
            }
            var title = consentTitle(locale, consent);
            out.println(MessageCatalogue.format(locale, "operator.consents.withdraw_confirm", Map.of(TITLE, title)));
            var step = consentStep(locale, consent);
            out.println(step != null
                                ? MessageCatalogue.format(locale, "operator.consents.withdraw_explain", Map.of("step", step))
                                : MessageCatalogue.format(locale, "operator.consents.asked_again", Map.of()));
            out.flush();
            if (!yes && noInput) {
                // Nothing may be asked, and only --yes answers a confirmation (03-dialogues.adoc#no-input).
                return needsYes(out, locale);
            }
            if (!yes && context.isInteractiveTerminal() && !confirmWithdraw(out, locale)) {
                return 0;
            }
            var response = context.runtime(true).send(HttpRequest.delete(MachineApiPaths.consent(id)));
            if (response.status() != 200) {
                out.flush();
                throw new OperatorRefusedException(CONFIG_VERB, response);
            }
            withdrawn = true;
            out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.consents.withdrawn", Map.of(COUNT, 1)),
                                OperatorStyle.of(context)));
            out.flush();
            return 0;
        }

        /**
         * @param locale  the interface locale
         * @param consent the consent
         * @return where the consent is asked again: the setup of its project for a kind of a project the
         *         record names, otherwise the step its kind belongs to, or {@code null} for a kind no
         *         step of the terminal asks, with or without a project
         */
        private static @Nullable String consentStep(String locale, ConsentRecord consent) {
            // The kind decides whether a step asks it at all: a consent to update a project's skills
            // names a project, and no setup asks it.
            var kind = consent.knownKind();
            var step = consentStep(locale, kind);
            var project = consent.project();
            if (step == null || project == null) {
                return step;
            }
            if (kind == ConsentKind.INSPECT_CHECKOUT || kind == ConsentKind.RUN_CHECKOUT_SCRIPTS
                                || kind == ConsentKind.MODEL_COST) {
                return MessageCatalogue.format(locale, "operator.consents.step.project_named",
                                    Map.of(PROJECT_NAME, TerminalSanitizer.sanitizeLine(project)));
            }
            return step;
        }

        /**
         * @param locale the interface locale
         * @param kind   the consent kind
         * @return the step the consent belongs to, numbered as the onboarding numbers its steps, or
         *         {@code null} for a kind no step of the terminal asks: a consent to updates, and a kind
         *         this client does not know
         */
        private static @Nullable String consentStep(String locale, @Nullable ConsentKind kind) {
            if (kind == null) {
                return null;
            }
            return switch (kind) {
                case SCAN_HARNESSES, FETCH_ICONS, PROBE_HARNESS_LOGIN, VERIFY_HARNESS_PROFILE ->
                    numberedStep(locale, OnboardingAspect.HARNESSES);
                case PROBE_HARNESS_MODELS, MODEL_ADVICE -> numberedStep(locale, OnboardingAspect.MODELS);
                case CHECK_CREDENTIAL_STORE -> numberedStep(locale, OnboardingAspect.CREDENTIALS);
                case SCAN_SPEECH_MODEL, TRANSCRIBE_BROWSER, TRANSCRIBE_PROVIDER ->
                    numberedStep(locale, OnboardingAspect.ROLES);
                case SCAN_PROVIDERS, VERIFY_PROVIDERS -> numberedStep(locale, OnboardingAspect.PROVIDERS);
                case INSPECT_CHECKOUT, RUN_CHECKOUT_SCRIPTS, MODEL_COST -> MessageCatalogue.format(locale,
                                    "operator.consents.step.project", Map.of());
                case AUTO_RUN -> MessageCatalogue.format(locale, "operator.consents.step.auto_run", Map.of());
                case UPDATE_KIT_SKILL -> MessageCatalogue.format(locale, "operator.consents.step.update_kit_skill", Map.of());
                case UPDATE_KIT_SERVER -> MessageCatalogue.format(locale, "operator.consents.step.update_kit_server", Map.of());
                case UPDATE_PROJECT_SKILL -> MessageCatalogue.format(locale, "operator.consents.step.update_project_skill", Map.of());
                case CHECK_KIT_UPDATES -> MessageCatalogue.format(locale, "operator.consents.step.check_kit_updates", Map.of());
                case INSTALL_RELEASE -> MessageCatalogue.format(locale, "operator.consents.step.install_release", Map.of());
                case CHECK_UPDATES -> MessageCatalogue.format(locale, "operator.consents.step.check_updates", Map.of());
            };
        }

        private static String numberedStep(String locale, OnboardingAspect aspect) {
            return MessageCatalogue.format(locale, "operator.consents.step_numbered", Map.of(
                                "step", aspect.step(),
                                "total", OnboardingAspect.FIRST_RUN_STEPS,
                                "name", MessageCatalogue.format(locale, aspect.stepNameKey(), Map.of())));
        }

        private boolean confirmWithdraw(PrintWriter out, String locale) throws IOException {
            var keep = MessageCatalogue.format(locale, "operator.key.keep", Map.of());
            try (var lease = context.openTerminal()) {
                return PromptKeys.BY_ENTER.equals(StartPrompt.on(context, out, lease.terminal(), locale).askOnce(
                                    PromptKeys.of(locale)
                                                        .asking(MessageCatalogue.format(locale,
                                                                            "operator.consents.withdraw_confirm_prompt", Map.of()))
                                                        .key(keep, MessageCatalogue.format(locale,
                                                                            "operator.consents.keep_prompt", Map.of())),
                                    CONSENTS_LABEL,
                                    MessageCatalogue.format(locale, "operator.consents.withdraw_confirm_help",
                                                        Map.of("keep", keep)),
                                    withdrawn));
            }
        }

        private void interact(PrintWriter out, String locale, MachineSettingsRecord settings) throws IOException {
            var current = settings;
            boolean first = true;
            try (var lease = context.openTerminal()) {
                var prompt = StartPrompt.on(context, out, lease.terminal(), locale);
                while (true) {
                    if (!first) {
                        printConsents(out, locale, current.consents());
                    }
                    first = false;
                    if (current.consents().isEmpty()) {
                        out.println(MessageCatalogue.format(locale, CONSENTS_NONE, Map.of()));
                        out.flush();
                        return;
                    }
                    out.flush();
                    var keys = PromptKeys.of(locale).numbers(current.consents().size(),
                                        MessageCatalogue.format(locale, "operator.consents.withdraw_prompt", Map.of()));
                    explainEach(keys, locale, current.consents());
                    var explanation = MessageCatalogue.format(locale, "operator.consents.explain_withdraw", Map.of());
                    var answer = withdrawn ? prompt.askAgain(keys, CONSENTS_LABEL, explanation)
                                        : prompt.askOnce(keys, CONSENTS_LABEL, explanation);
                    if (answer == null) {
                        return;
                    }
                    var chosen = current.consents().get(Integer.parseInt(answer) - 1);
                    if (!MachineApiPaths.isConsentId(chosen.consentId())) {
                        // The runtime names no id for it, or none that addresses it: the list says so
                        // and asks again.
                        out.println(MessageCatalogue.format(locale, NO_CONSENT_ID, Map.of()));
                        continue;
                    }
                    withdraw(out, locale, chosen);
                    current = new ConfigCommand(context).readSettings();
                }
            }
        }

    }

    @Command(name = "documents", description = "Configures documents mode.")
    @OperatorVerb
    static final class DocumentsCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--mode", converter = ClosedSet.DocumentsModes.class,
                            completionCandidates = ClosedSet.DocumentsModes.class, description = "Mode: copy, move, ask")
        @Nullable
        String mode;

        @Option(names = {"-y", "--yes"},
                            description = "Record the mode without the confirmation, and apply it again on a conflict")
        boolean yes;

        DocumentsCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            var locale = context.clientEnvironment().locale();
            MachineSettingsRecord settings;
            try {
                settings = new ConfigCommand(context).readSettings();
            } catch (OperatorRefusedException refusal) {
                // The line names what the refusal does not: the documents mode is a machine setting.
                var err = spec.commandLine().getErr();
                err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "operator.config.documents_unavailable",
                                    Map.of(REASON, refusal.message(locale)))));
                err.flush();
                return refusal.exitCode();
            }
            var chosen = mode;
            if (chosen == null || chosen.isBlank()) {
                printChoice(out, locale, settings.documentsMode(), null);
            }
            if ((chosen == null || chosen.isBlank()) && noInput) {
                // Nothing may be asked: the option that answers the choice is named (03-dialogues.adoc#no-input).
                out.println(MessageCatalogue.format(locale, NEEDS_CHOICE,
                                    Map.of(OPTION, "--mode " + Stream.of(DocumentsMode.values())
                                                        .map(DocumentsMode::wireValue).collect(Collectors.joining("|")))));
                out.flush();
                return StartPrompt.EXIT_NOT_FINISHED;
            }
            if (chosen == null || chosen.isBlank()) {
                chosen = readChoice(out, locale, settings.documentsMode());
                if (chosen == null) {
                    out.println(MessageCatalogue.format(locale, "operator.config.documents_unchanged", Map.of()));
                    out.flush();
                    return 0;
                }
            }
            printChoice(out, locale, settings.documentsMode(), chosen);
            if (!yes && noInput) {
                // --mode answers the mode, not its confirmation: only --yes does (03-dialogues.adoc#no-input).
                return needsYes(out, locale);
            }
            if (!yes && context.isInteractiveTerminal() && !confirmApply(out, locale, chosen)) {
                out.println(MessageCatalogue.format(locale, "operator.config.documents_unchanged", Map.of()));
                out.flush();
                return 0;
            }
            return apply(out, locale, settings, chosen);
        }

        private void printChoice(PrintWriter out, String locale, DocumentsMode current, @Nullable String chosen) {
            out.println(OperatorStyle.of(context).paint(Style.Role.PLACE,
                                MessageCatalogue.format(locale, "onboard.settings.documents.title", Map.of())));
            // The name, with the mark of the mode that applies, is a column as wide as its longest
            // cell, so every text starts at one position (08-transcripts-later.adoc).
            var names = new ArrayList<String>();
            int nameWidth = 0;
            for (var candidate : DocumentsMode.values()) {
                var marks = new StringBuilder();
                if (candidate == current) {
                    marks.append(' ').append(Glyphs.ARROW_LEFT);
                }
                if (candidate.wireValue().equals(chosen)) {
                    marks.append(' ').append(Glyphs.EDITABLE);
                }
                var name = MessageCatalogue.format(locale, DOCUMENTS_TEXT_PREFIX + candidate.wireValue(), Map.of())
                                    + marks;
                names.add(name);
                nameWidth = Math.max(nameWidth, AsciiOutput.cells(out, name));
            }
            int idx = 0;
            for (var candidate : DocumentsMode.values()) {
                var name = names.get(idx++);
                var text = MessageCatalogue.format(locale,
                                    DOCUMENTS_TEXT_PREFIX + candidate.wireValue() + "_text", Map.of());
                out.println(MessageCatalogue.format(locale, "onboard.settings.documents.row",
                                    Map.of(INDEX, idx, "name",
                                                        AsciiOutput.pad(out, name, nameWidth),
                                                        "text", text)));
            }
            out.flush();
        }

        private boolean confirmApply(PrintWriter out, String locale, String wireMode) throws IOException {
            var modeName = MessageCatalogue.format(locale, DOCUMENTS_TEXT_PREFIX + wireMode, Map.of());
            var optional = openTerminalOrNull();
            if (optional.isEmpty()) {
                return false;
            }
            var back = MessageCatalogue.format(locale, "operator.key.back", Map.of());
            try (var lease = optional.get()) {
                return PromptKeys.BY_ENTER.equals(StartPrompt.on(context, out, lease.terminal(), locale).askOnce(
                                    PromptKeys.of(locale)
                                                        .asking(MessageCatalogue.format(locale,
                                                                            "operator.config.documents_confirm",
                                                                            Map.of("mode", modeName)))
                                                        .key(back, MessageCatalogue.format(locale, "operator.dialogue.back",
                                                                            Map.of())),
                                    DOCUMENTS_LABEL,
                                    MessageCatalogue.format(locale, "operator.config.documents_help", Map.of("back", back))));
            }
        }

        private Optional<OperatorContext.TerminalLease> openTerminalOrNull() {
            try {
                return Optional.of(context.openTerminal());
            } catch (IOException _) {
                // No terminal to ask on: the run changes nothing.
                return Optional.empty();
            }
        }

        private @Nullable String readChoice(PrintWriter out, String locale, DocumentsMode current) throws IOException {
            if (!context.isInteractiveTerminal()) {
                return null;
            }
            var optional = openTerminalOrNull();
            if (optional.isEmpty()) {
                return null;
            }
            try (var lease = optional.get()) {
                var values = DocumentsMode.values();
                var answer = StartPrompt.on(context, out, lease.terminal(), locale).askOnce(PromptKeys.of(locale)
                                                        .asking(MessageCatalogue.format(locale,
                                                                            "operator.config.documents_prompt", Map.of()))
                                                        .numbers(values.length),
                                    DOCUMENTS_LABEL,
                                    MessageCatalogue.format(locale, NO_EXPLANATION, Map.of()));
                var chosen = PromptKeys.BY_ENTER.equals(answer) ? current : values[Integer.parseInt(answer) - 1];
                return chosen == current ? null : chosen.wireValue();
            }
        }

        private int apply(PrintWriter out, String locale, MachineSettingsRecord settings, String value)
                            throws IOException {
            var request = new MachineSettingsUpdateRequest("documents_mode", value, settings.revision());
            var response = context.runtime(true).send(HttpRequest.json("PUT", MACHINE_SETTINGS_PATH, request.toJson()));
            if (response.status() == 409) {
                var conflict = conflictResult(response);
                out.println(MessageCatalogue.format(locale, CONFLICT_CHANGED,
                                    Map.of(VALUE, modeInWords(locale, conflict.currentValue()))));
                out.flush();
                if (yes || (context.isInteractiveTerminal() && confirmRetry(locale))) {
                    var retry = new MachineSettingsUpdateRequest("documents_mode", value, conflict.revision());
                    response = context.runtime(true).send(HttpRequest.json("PUT", MACHINE_SETTINGS_PATH, retry.toJson()));
                } else {
                    out.println(MessageCatalogue.format(locale, NO_SETTING, Map.of()));
                    out.flush();
                    return 0;
                }
            }
            if (response.status() == 200 || response.status() == 204) {
                out.println(OperatorStyle.done(MessageCatalogue.format(locale, "onboard.settings.documents.done",
                                    Map.of("mode", value)), OperatorStyle.of(context)));
                out.flush();
                return 0;
            }
            out.flush();
            throw new OperatorRefusedException(CONFIG_VERB, response);
        }

        /**
         * @param conflict a {@code 409} answer to a write of the machine settings
         * @return what it names
         * @throws OperatorRefusedException the runtime's refusal, when the body cannot be read as a conflict
         */
        private static MachineSettingsUpdateResult conflictResult(HttpResponse conflict) throws OperatorRefusedException {
            try {
                return MachineSettingsUpdateResult.fromJson(conflict.bodyText());
            } catch (IOException _) {
                throw new OperatorRefusedException(CONFIG_VERB, conflict);
            }
        }

        /** @return the mode as the choice names it, or the value as it came where it is no mode */
        private static String modeInWords(String locale, @Nullable String wire) {
            if (wire == null || wire.isBlank()) {
                return MessageCatalogue.format(locale, "common.none", Map.of());
            }
            for (var candidate : DocumentsMode.values()) {
                if (candidate.wireValue().equals(wire)) {
                    return MessageCatalogue.format(locale, DOCUMENTS_TEXT_PREFIX + wire, Map.of());
                }
            }
            return TerminalSanitizer.sanitizeLine(wire);
        }

        private boolean confirmRetry(String locale) throws IOException {
            return applyAgain(context, spec.commandLine().getOut(), locale);
        }
    }

    /**
     * Ends a run that may ask nothing at a confirmation the line did not give.
     *
     * @param out the verb's output
     * @return the exit code of a run that stopped at a choice
     */
    private static int needsYes(PrintWriter out, String locale) {
        out.println(MessageCatalogue.format(locale, NEEDS_CHOICE, Map.of(OPTION, "--yes")));
        out.flush();
        return StartPrompt.EXIT_NOT_FINISHED;
    }

    /**
     * @param err the verb's error output
     * @return the exit code of a verb that named a blank {@code --plan}
     */
    private static int blankPlan(OperatorContext context, PrintWriter err) {
        return refuse(err, MessageCatalogue.format(context.clientEnvironment().locale(),
                            "operator.actions.plan_blank", Map.of()));
    }

    /**
     * Refuses {@code --project} and the options of a later run beside {@code --plan}, before the operator is
     * checked: the plan's settings are changed in their own dialogue, which takes none of them. A blank plan names no plan and
     * is refused for that ({@link #blankPlan}).
     *
     * @param spec  the verb
     * @param plan  the plan the line names, or {@code null}
     * @param given for {@code --project} and each option that answers a later run, whether the line carries it
     * @throws CommandLine.ParameterException the usage error of the combination
     */
    private static void refuseBesidePlan(OperatorContext context, CommandSpec spec, @Nullable String plan,
                        boolean... given) {
        if (plan == null || plan.isBlank()) {
            return;
        }
        for (var option : given) {
            if (option) {
                throw Usage.refuse(spec, context.locale(), "operator.actions.plan_option_exclusive", Map.of());
            }
        }
    }

    /** The common options of an aspect verb ({@code 01-commands.adoc}: common). */
    static final class CommonAnswers {

        @Option(names = {"-y", "--yes"}, description = "Confirm the displayed change")
        boolean yes;

        @Option(names = "--consent",
                            description = "Consent for this run only: the kind the stopped run names, such as scan_harnesses")
        @Nullable
        List<String> consent;

        /** @return whether the line carries one of them */
        boolean given() {
            return yes || consent != null;
        }

        /**
         * @param facts    the facts the verb answers a state with
         * @param noAdvice whether the model advice consent is answered with no
         * @param noInput  whether the run stops at a choice it was not given
         * @return the answers the verb carries
         */
        ConfigAspectRun.Answers answers(Map<String, String> facts, boolean noAdvice, boolean noInput) {
            return new ConfigAspectRun.Answers(facts, consent != null ? consent : List.of(), false, noAdvice, yes,
                                noInput);
        }
    }
}

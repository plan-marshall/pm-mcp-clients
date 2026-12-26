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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Callable;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jspecify.annotations.Nullable;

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
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine.Command;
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
    private static final String INDEX = "index";
    private static final String TITLE = "title";
    private static final String RANGE = "range";
    private static final String ASPECT = "aspect";
    private static final String REASON = "reason";
    private static final String CONFLICT = "conflict";
    private static final String ERROR = "error";
    private static final String SHOW_UNREADABLE = "operator.config.show.unreadable";
    private static final String CHECK_UNREADABLE = "operator.config.check.unreadable";
    static final String NO_SETTING = "operator.settings.no_setting";
    private static final String APPLY_AGAIN = "operator.settings.apply_again";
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
    private static final String NO_EXPLANATION = "operator.dialogue.no_explanation";
    private static final String NOT_OFFERED = "operator.dialogue.not_offered";
    private static final String INPUT = "input";
    private static final String OFFERED = "offered";
    private static final String CONSENTS_NONE = "operator.consents.none";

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
        if (!context.isInteractiveTerminal() || items.isEmpty()) {
            printSettings(out, locale, items);
            out.flush();
            return 0;
        }
        boolean firstMenu = true;
        while (true) {
            printSettings(out, locale, items);
            out.flush();
            var chosen = readMenuChoice(out, locale, items, firstMenu);
            firstMenu = false;
            if (chosen == null) {
                out.flush();
                return 0;
            }
            var code = PmOperator.execute(context, out, out, chosen.command().toArray(new String[0]));
            if (code == StartPrompt.EXIT_INTERRUPTED) {
                out.flush();
                return code;
            }
            settings = readSettingsQuiet();
            items = settings != null ? itemsOf(locale, settings, devicesItem(locale)) : itemsOfValues(locale);
            if (items.isEmpty()) {
                printSettings(out, locale, items);
                out.flush();
                return 0;
            }
        }
    }

    private @Nullable Item readMenuChoice(PrintWriter out, String locale, List<Item> items, boolean firstMenu)
                        throws IOException {
        try (var lease = context.openTerminal()) {
            var reader = LineReaderBuilder.builder().terminal(lease.terminal()).build();
            var prompt = AsciiOutput.text(context, settingsPrompt(locale, items.size()));
            while (true) {
                out.print(prompt);
                out.flush();
                var line = readMenuLine(out, locale, reader, firstMenu);
                if (line == null) {
                    return null;
                }
                var trimmed = line.trim();
                if (leaves(locale, trimmed)) {
                    return null;
                }
                var chosen = itemFor(trimmed, items);
                if (chosen != null) {
                    return chosen;
                }
                printMenuRefusal(out, locale, trimmed, items.size());
            }
        }
    }

    private @Nullable String readMenuLine(PrintWriter out, String locale, LineReader reader,
                        boolean firstMenu) throws IOException {
        try {
            return reader.readLine("");
        } catch (EndOfFileException _) {
            if (firstMenu) {
                // the reader's own exception carries no message, so the refusal names the cause itself
                out.println();
                out.flush();
                throw new OperatorRefusedException(
                                    MessageCatalogue.format(locale, "operator.settings.input_ended", Map.of()));
            }
            return null;
        }
    }

    private static boolean leaves(String locale, String trimmed) {
        return trimmed.isEmpty() || "q".equalsIgnoreCase(trimmed) || ChoicePrompt.isLeave(locale, trimmed);
    }

    private static @Nullable Item itemFor(String trimmed, List<Item> items) {
        var choice = choiceNumber(trimmed);
        return choice >= 1 && choice <= items.size() ? items.get(choice - 1) : null;
    }

    private static int choiceNumber(String trimmed) {
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException _) {
            return 0;
        }
    }

    private static void printMenuRefusal(PrintWriter out, String locale, String trimmed, int count) {
        if ("?".equals(trimmed)) {
            out.println(MessageCatalogue.format(locale, NO_EXPLANATION, Map.of()));
        } else {
            out.println(MessageCatalogue.format(locale, NOT_OFFERED, Map.of(
                                INPUT, OutputSafety.stripControlSequences(trimmed),
                                OFFERED, "1-" + count + ", " + ChoicePrompt.leaveKey(locale))));
        }
        out.flush();
    }

    private String settingsPrompt(String locale, int count) {
        return OperatorStyle.of(context).paint(Style.Role.PLACE, MessageCatalogue.format(locale,
                            "operator.settings.open_prompt", Map.of(RANGE, "1-" + count)))
                            + "   " + ChoicePrompt.leaveKey(locale) + ") "
                            + MessageCatalogue.format(locale, "operator.devices.leave", Map.of())
                            + "   ?   " + Glyphs.CHEVRON + " ";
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
            var length = item.label().length();
            labelWidth = Math.max(labelWidth, length > LABEL_COLUMN ? LABEL_COLUMN : length);
        }
        int number = 1;
        @Nullable String group = null;
        for (var item : items) {
            var itemGroup = item.group();
            if (itemGroup != null && !itemGroup.equals(group)) {
                group = itemGroup;
                out.println("  " + style.paint(Style.Role.PLACE, MessageCatalogue.format(locale, itemGroup, Map.of())));
            }
            out.println(MessageCatalogue.format(locale, "operator.settings.row", Map.of(
                                INDEX, rightAligned(String.valueOf(number++), indexWidth),
                                "name", pad(shortened(item.label()), labelWidth),
                                VALUE, OperatorStyle.paintWarning(item.value(), style))));
        }
    }

    /**
     * @param label a row's label
     * @return the label, shortened to the label column so a long one never pushes the value column
     *         past the screen's width
     */
    private static String shortened(String label) {
        if (label.length() <= LABEL_COLUMN) {
            return label;
        }
        return label.substring(0, LABEL_COLUMN - 1) + Glyphs.ELLIPSIS;
    }

    private static String rightAligned(String text, int width) {
        var padded = new StringBuilder();
        for (int index = text.length(); index < width; index++) {
            padded.append(' ');
        }
        return padded + text;
    }

    private static String pad(String text, int width) {
        var padded = new StringBuilder(text);
        for (int index = text.length(); index < width; index++) {
            padded.append(' ');
        }
        return padded.toString();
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
     * Renders the effective values: the key in one column, the value in the next, and the origin in a
     * column of its own so it survives a copy into an issue ({@code 02-levels.adoc#origins}).
     */
    private static void printValues(PrintWriter out, String locale, List<ConfigValueResource> values) {
        out.println(MessageCatalogue.format(locale, "operator.config.show.title", Map.of()));
        int keyWidth = 0;
        int valueWidth = 0;
        for (var value : values) {
            keyWidth = Math.max(keyWidth, TerminalSanitizer.sanitizeLine(value.key()).length());
            valueWidth = Math.max(valueWidth, renderedValue(locale, value).length());
        }
        for (var value : values) {
            var line = MessageCatalogue.format(locale, "operator.config.show.row", Map.of(
                                "key", pad(TerminalSanitizer.sanitizeLine(value.key()), keyWidth),
                                VALUE, pad(renderedValue(locale, value), valueWidth),
                                "origin", levelText(locale, value.origin())));
            if (value.overrides() != null) {
                line += "   " + MessageCatalogue.format(locale, "operator.config.show.overrides",
                                    Map.of("overridden", levelText(locale, value.overrides())));
            }
            out.println(line);
        }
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
            var expired = credential.heldPlan() != null
                                ? MessageCatalogue.format(locale, "operator.settings.tokens.expired",
                                Map.of(COUNT, 1))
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
        var project = ProjectSelector.namesProject(args) || level.hasMatchedOption("--project");
        var plan = ProjectSelector.asksForPlan(args) || level.hasMatchedOption("--plan");
        if (oneLevel(machine, project ? "" : null, plan ? "" : null)) {
            return null;
        }
        return refuse(err, MessageCatalogue.format(context.clientEnvironment().locale(), ONE_LEVEL, Map.of()));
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
        err.println(line);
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
                            Map.of("key", key, ASPECT, aspect, "command", command));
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
        long revision;
        try {
            revision = revisionOf(change.locale(), context, change.readPath(), change.key());
        } catch (OperatorRefusedException refusal) {
            RefusalRenderer.render(change.err(), change.locale(), refusal);
            return WriteOutcome.FAILED;
        }
        var response = sendChange(context, deletion, change.writePath(), value, revision);
        if (response.status() == 200 || response.status() == 204) {
            change.out().println(change.doneLine());
            change.out().flush();
            return WriteOutcome.APPLIED;
        }
        var conflict = response.status() == 409 ? conflictOf(response.bodyText()) : null;
        if (conflict == null) {
            failed(change, new OperatorRefusedException(CONFIG_VERB, response));
            return WriteOutcome.FAILED;
        }
        return resolveConflict(context, change, deletion, value, noInput, conflict);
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
        return 0;
    }

    private static HttpResponse sendChange(OperatorContext context, boolean deletion, String writePath,
                        @Nullable Object value, long revision) throws IOException {
        var body = deletion ? ConfigValueChange.deletion(revision).toJson()
                            : new ConfigValueChange(value, revision).toJson();
        return context.runtime(true).send(HttpRequest.json(deletion ? "DELETE" : "PUT", writePath, body));
    }

    private static WriteOutcome resolveConflict(OperatorContext context, Change change, boolean deletion,
                        @Nullable Object value, boolean noInput, ConfigValueResource current) throws IOException {
        var currentConflict = current;
        var targetRevision = current.revision();
        while (true) {
            var rendered = renderedValue(change.locale(), currentConflict);
            if (noInput) {
                // The --no-input stop prints the state and the option that answers it on stdout,
                // as `plan settings` does (01-commands.adoc#direct-verbs).
                change.out().println(MessageCatalogue.format(change.locale(), "common.conflict.changed",
                                    Map.of(VALUE, rendered)));
                change.out().println(MessageCatalogue.format(change.locale(), "common.conflict.no_input",
                                    Map.of(VALUE, rendered)));
                change.out().flush();
                return WriteOutcome.NEEDS_INPUT;
            }
            // A change another client overtook is refused: its line goes to stderr, not stdout.
            change.out().flush();
            change.err().println(MessageCatalogue.format(change.locale(), "common.conflict.changed",
                                Map.of(VALUE, rendered)));
            change.err().flush();
            if (!context.isInteractiveTerminal()) {
                change.err().println(MessageCatalogue.format(change.locale(), NO_SETTING, Map.of()));
                change.err().flush();
                return WriteOutcome.NEEDS_INPUT;
            }
            if (!applyAgain(context, change.out(), change.locale())) {
                change.out().println(MessageCatalogue.format(change.locale(), NO_SETTING, Map.of()));
                change.out().flush();
                return WriteOutcome.KEPT;
            }
            var retry = sendChange(context, deletion, change.writePath(), value, targetRevision);
            if (retry.status() == 200 || retry.status() == 204) {
                change.out().println(change.doneLine());
                change.out().flush();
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
     * operator's value again, the keep key of the catalogue or leaving keeps the current value, and
     * any other answer is not offered and is asked again, so a typo never overwrites another
     * client's value.
     */
    static boolean applyAgain(OperatorContext context, PrintWriter out, String locale) throws IOException {
        var keep = MessageCatalogue.format(locale, KEEP_CURRENT, Map.of());
        try (var lease = context.openTerminal()) {
            var reader = LineReaderBuilder.builder().terminal(lease.terminal()).build();
            while (true) {
                String line;
                try {
                    line = reader.readLine(AsciiOutput.text(context,
                                        MessageCatalogue.format(locale, APPLY_AGAIN, Map.of("keep", keep))));
                } catch (EndOfFileException _) {
                    line = null;
                }
                // An end of input is no answer: keeping the current value never overwrites another client's.
                if (line == null) {
                    return false;
                }
                var answer = line.trim();
                if (answer.isEmpty()) {
                    return true;
                }
                if (keep.equalsIgnoreCase(answer) || ChoicePrompt.isLeave(locale, answer)) {
                    return false;
                }
                out.println(MessageCatalogue.format(locale, NOT_OFFERED, Map.of(
                                    INPUT, OutputSafety.stripControlSequences(answer), OFFERED, keep)));
                out.flush();
            }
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

        @Option(names = "--project", description = "Project scope")
        @Nullable
        String project;

        @Option(names = "--plan", description = "Plan scope")
        @Nullable
        String plan;

        ShowCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            var locale = context.clientEnvironment().locale();
            var out = spec.commandLine().getOut();
            if (!oneLevel(machine, project, plan)) {
                return refuse(spec.commandLine().getErr(), MessageCatalogue.format(locale, ONE_LEVEL, Map.of()));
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
                return refuse(spec.commandLine().getErr(), MessageCatalogue.format(locale,
                                    "operator.config.show.unknown", Map.of("key", Objects.toString(key, ""))));
            }
            ConfigCommand.printValues(out, locale, selected);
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
                err.println(MessageCatalogue.format(locale, CHECK_UNREADABLE,
                                    Map.of(REASON, Objects.toString(e.getMessage(),
                                                        MessageCatalogue.format(locale,
                                                                            "operator.config.check.runtime_unreachable",
                                                                            Map.of())))));
                err.flush();
                return null;
            }
        }

        private static int cannotRun(PrintWriter err, String message) {
            err.println(message);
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

        @Parameters(index = "0", description = "Configuration key")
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

        @Option(names = "--no-input", description = "Stop at a conflict instead of asking")
        boolean noInput;

        SetCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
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
            if (!oneLevel(machine, project, plan)) {
                return refuse(err, MessageCatalogue.format(locale, ONE_LEVEL, Map.of()));
            }
            var done = MessageCatalogue.format(locale, "operator.config.set_done",
                                Map.of("key", key, VALUE, value));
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

    @Command(name = "unset", description = "Unsets a configuration key.")
    @OperatorVerb
    static final class UnsetCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Configuration key")
        String key = "";

        @Option(names = "--machine", description = "Remove the machine level's value (the default)")
        boolean machine;

        @Option(names = "--project", description = "Remove this project's value")
        @Nullable
        String project;

        @Option(names = "--plan", description = "Remove this plan's value")
        @Nullable
        String plan;

        @Option(names = "--no-input", description = "Stop at a conflict instead of asking")
        boolean noInput;

        UnsetCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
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
            if (!oneLevel(machine, project, plan)) {
                return refuse(err, MessageCatalogue.format(locale, ONE_LEVEL, Map.of()));
            }
            var done = MessageCatalogue.format(locale, "operator.config.unset_done", Map.of("key", key));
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

        @Option(names = "--interface", description = "Interface locale")
        @Nullable
        String interfaceLocale;

        @Option(names = "--model", description = "Model text locale or 'same'")
        @Nullable
        String modelLocale;

        @Option(names = "--project", description = "The project whose own level is shown and changed")
        @Nullable
        String project;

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
                                project, ConfigAspectRun.Answers.of(facts));
        }
    }

    @Command(name = "harnesses", description = "Configures coding agent harnesses.")
    @OperatorVerb
    static final class HarnessesCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--add", description = "Harness client ID to add")
        @Nullable
        List<String> add;

        @Option(names = "--remove", description = "Harness client ID to remove")
        @Nullable
        List<String> remove;

        @Option(names = "--default", description = "Default harness client ID")
        @Nullable
        String defaultHarness;

        @Option(names = "--no-icons", description = "Disable harness icon fetching")
        boolean noIcons;

        @Option(names = "--no-input", description = "Do not prompt if choices needed")
        boolean noInput;

        @Option(names = {"-y", "--yes"}, description = "Confirm the displayed change")
        boolean yes;

        @Option(names = "--consent", description = "Grant consent for operation")
        @Nullable
        List<String> consent;

        @Option(names = "--project", description = "The project whose own level is shown and changed")
        @Nullable
        String project;

        HarnessesCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            if (project != null) {
                return noProjectLevel(context, spec.commandLine().getErr(), HARNESSES);
            }
            var facts = new LinkedHashMap<String, String>();
            if (add != null && !add.isEmpty()) {
                facts.put("add", String.join(",", add));
            }
            if (remove != null && !remove.isEmpty()) {
                facts.put("remove", String.join(",", remove));
            }
            if (defaultHarness != null) facts.put("default", defaultHarness);
            var answers = new ConfigAspectRun.Answers(facts,
                                consent != null ? consent : List.of(), noIcons, false, yes, noInput);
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

        @Option(names = "--allow", description = "Allow client_id:model")
        @Nullable
        List<String> allow;

        @Option(names = "--no-advice", description = "Decline model advice")
        boolean noAdvice;

        @Option(names = "--project", description = "The project whose own level is shown and changed")
        @Nullable
        String project;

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
            var answers = new ConfigAspectRun.Answers(facts, List.of(), false, noAdvice, false, false);
            return ConfigAspectRun.run(context, spec.commandLine().getOut(), spec.commandLine().getErr(), MODELS,
                                project, answers);
        }
    }

    @Command(name = "roles", description = "Configures role assignments.")
    @OperatorVerb
    static final class RolesCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--defaults", description = "Reset to default role assignments")
        boolean defaults;

        @Option(names = "--plan", description = "The plan whose own settings are shown and changed")
        @Nullable
        String plan;

        @Option(names = "--project", description = "The project whose own level is shown and changed")
        @Nullable
        String project;

        @Option(names = "--set", description = "Set role=client:model[:effort]")
        @Nullable
        List<String> set;

        @Option(names = "--reset", description = "Reset specific role")
        @Nullable
        String reset;

        @Option(names = "--reset-all", description = "Reset all roles")
        boolean resetAll;

        RolesCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            if (plan != null) {
                if (plan.isBlank()) {
                    return blankPlan(context, spec.commandLine().getErr());
                }
                if (defaults || set != null || reset != null || resetAll) {
                    return exclusive(context, spec.commandLine().getErr());
                }
                return PlanSettingsDialogue.run(context, out, plan, ROLES, false);
            }
            var facts = new LinkedHashMap<String, String>();
            if (defaults) facts.put("defaults", "true");
            if (set != null && !set.isEmpty()) facts.put("set", String.join(",", set));
            if (reset != null) facts.put("reset", reset);
            if (resetAll) facts.put("reset_all", "true");
            return ConfigAspectRun.run(context, out, spec.commandLine().getErr(), ROLES, project,
                                ConfigAspectRun.Answers.of(facts));
        }
    }

    @Command(name = "credentials", description = "Configures credential storage.")
    @OperatorVerb
    static final class CredentialsCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--store", description = "Credential store type: os or file")
        @Nullable
        String store;

        @Option(names = "--project", description = "The project whose own level is shown and changed")
        @Nullable
        String project;

        CredentialsCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            if (project != null) {
                return noProjectLevel(context, spec.commandLine().getErr(), CREDENTIALS);
            }
            var facts = new LinkedHashMap<String, String>();
            if (store != null) facts.put("current", store);
            return ConfigAspectRun.run(context, spec.commandLine().getOut(), spec.commandLine().getErr(), CREDENTIALS,
                                ConfigAspectRun.Answers.of(facts));
        }
    }

    @Command(name = "providers", description = "Configures external providers.")
    @OperatorVerb
    static final class ProvidersCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--plan", description = "The plan whose own settings are shown and changed")
        @Nullable
        String plan;

        @Option(names = "--use", description = "Providers to use")
        @Nullable
        List<String> use;

        @Option(names = "--without", description = "Providers to exclude")
        @Nullable
        List<String> without;

        @Option(names = "--verify", description = "Verify recorded providers")
        boolean verify;

        @Option(names = "--project", description = "The project whose own level is shown and changed")
        @Nullable
        String project;

        ProvidersCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            if (plan != null) {
                if (plan.isBlank()) {
                    return blankPlan(context, spec.commandLine().getErr());
                }
                if (use != null || without != null || verify) {
                    return exclusive(context, spec.commandLine().getErr());
                }
                return PlanSettingsDialogue.run(context, out, plan, PROVIDERS, false);
            }
            var facts = new LinkedHashMap<String, String>();
            if (use != null && !use.isEmpty()) facts.put("use", String.join(",", use));
            if (without != null && !without.isEmpty()) facts.put("without", String.join(",", without));
            if (verify) facts.put("verify", "true");
            return ConfigAspectRun.run(context, out, spec.commandLine().getErr(), PROVIDERS, project,
                                ConfigAspectRun.Answers.of(facts));
        }
    }

    @Command(name = "plan-defaults", description = "Configures plan execution defaults.")
    @OperatorVerb
    static final class PlanDefaultsCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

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

        @Option(names = "--yes", description = "Confirm changes")
        boolean yes;

        PlanDefaultsCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            if (plan != null) {
                if (plan.isBlank()) {
                    return blankPlan(context, spec.commandLine().getErr());
                }
                if (landing != null || method != null || asking != null || posture != null || yes) {
                    return exclusive(context, spec.commandLine().getErr());
                }
                return PlanSettingsDialogue.run(context, out, plan, PLAN_DEFAULTS, false);
            }
            var facts = new LinkedHashMap<String, String>();
            if (landing != null) facts.put("landing", landing);
            if (method != null) facts.put("method", method);
            if (asking != null) facts.put("asking", asking);
            if (posture != null) facts.put("posture", posture);
            var answers = new ConfigAspectRun.Answers(facts, List.of(), false, false, yes, false);
            return ConfigAspectRun.run(context, out, spec.commandLine().getErr(), PLAN_DEFAULTS, project,
                                answers);
        }
    }

    /**
     * Refuses {@code --project} on an aspect whose only level is the machine, with the usage exit code.
     *
     * @param context the operator context
     * @param err     the error output
     * @param aspect  the aspect's verb name
     * @return the usage exit code
     */
    private static int noProjectLevel(OperatorContext context, PrintWriter err, String aspect) {
        err.println(MessageCatalogue.format(context.clientEnvironment().locale(),
                            "operator.config.aspect_no_project_level", Map.of(ASPECT, aspect)));
        err.flush();
        return 2;
    }

    @Command(name = "consents", description = "Lists the remembered consents to withdraw one.")
    @OperatorVerb
    static final class ConsentsCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--withdraw", description = "Withdraw the remembered consent of this kind")
        @Nullable
        String withdraw;

        @Option(names = {"-y", "--yes"}, description = "Withdraw without the confirmation")
        boolean yes;

        ConsentsCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            var locale = context.clientEnvironment().locale();
            var settings = new ConfigCommand(context).readSettings();
            var consents = settings.consents();
            if (consents.isEmpty()) {
                out.println(MessageCatalogue.format(locale, CONSENTS_NONE, Map.of()));
                out.flush();
                return 0;
            }
            printConsents(out, locale, consents);
            out.println();
            out.println(MessageCatalogue.format(locale, "operator.consents.asked_again", Map.of()));
            if (withdraw != null && !withdraw.isBlank()) {
                return withdrawByKind(out, locale, settings, withdraw);
            }
            if (context.isInteractiveTerminal()) {
                interact(out, locale, settings);
            }
            out.flush();
            return 0;
        }

        private void printConsents(PrintWriter out, String locale, List<ConsentRecord> consents) {
            out.println(MessageCatalogue.format(locale, "operator.consents.title", Map.of()));
            int idx = 1;
            for (var consent : consents) {
                out.println(MessageCatalogue.format(locale, "operator.consents.row", Map.of(
                                    INDEX, idx++, TITLE, MessageCatalogue.format(locale, consent.titleKey(), Map.of()),
                                    "kind", consent.kind().wireValue())));
                out.println(MessageCatalogue.format(locale, "operator.consents.row_detail", Map.of(
                                    "when", grantedAt(consent, locale),
                                    "where", consent.channel() != null
                                                        ? TerminalSanitizer.sanitizeLine(consent.channel())
                                                        : MessageCatalogue.format(locale, "operator.consents.channel_terminal",
                                                        Map.of()))));
            }
        }

        private String grantedAt(ConsentRecord consent, String locale) {
            var moment = StatusCommand.formatMoment(locale, consent.grantedAt(), context.clock());
            return moment == null ? "" : TerminalSanitizer.sanitizeLine(moment);
        }

        private int withdrawByKind(PrintWriter out, String locale, MachineSettingsRecord settings, String kind)
                            throws IOException {
            for (var consent : settings.consents()) {
                if (consent.kind().wireValue().equals(kind)) {
                    return withdraw(out, locale, settings, consent);
                }
            }
            out.flush();
            return refuse(spec.commandLine().getErr(),
                                MessageCatalogue.format(locale, CONSENTS_NONE, Map.of()));
        }

        private int withdraw(PrintWriter out, String locale, MachineSettingsRecord settings, ConsentRecord consent)
                            throws IOException {
            var title = MessageCatalogue.format(locale, consent.titleKey(), Map.of());
            out.println(MessageCatalogue.format(locale, "operator.consents.withdraw_confirm", Map.of(TITLE, title)));
            out.println(MessageCatalogue.format(locale, "operator.consents.withdraw_machine_wide", Map.of()));
            out.println(MessageCatalogue.format(locale, "operator.consents.withdraw_explain",
                                Map.of("step", consentStep(locale, consent.kind()))));
            out.println(MessageCatalogue.format(locale, "operator.consents.withdraw_consequence", Map.of()));
            out.flush();
            if (!yes && context.isInteractiveTerminal() && !confirmWithdraw(out, locale)) {
                return 0;
            }
            var request = MachineSettingsUpdateRequest.withdrawConsent(consent.kind(), settings.revision());
            var response = context.runtime(true).send(
                                HttpRequest.json("PUT", MACHINE_SETTINGS_PATH, request.toJson()));
            if (response.status() == 200) {
                out.println(MessageCatalogue.format(locale, "operator.consents.withdrawn", Map.of(COUNT, 1)));
                out.flush();
                return 0;
            }
            if (response.status() == 409) {
                var current = "";
                try {
                    var result = MachineSettingsUpdateResult.fromJson(response.bodyText());
                    current = result.currentValue() != null ? result.currentValue() : "";
                } catch (IOException _) {
                    // An unreadable conflict body names no value; the catalogue's fallback names it.
                }
                if (current.isBlank()) {
                    current = MessageCatalogue.format(locale, "common.none", Map.of());
                }
                out.println(MessageCatalogue.format(locale, "operator.settings.kept",
                                    Map.of(VALUE, TerminalSanitizer.sanitizeLine(current))));
                out.flush();
                return 0;
            }
            out.flush();
            throw new OperatorRefusedException(CONFIG_VERB, response);
        }

        /**
         * @param locale the interface locale
         * @param kind   the consent kind
         * @return the step the consent belongs to, numbered as the onboarding numbers its steps
         */
        private static String consentStep(String locale, ConsentKind kind) {
            var aspect = switch (kind) {
                case SCAN_HARNESSES, FETCH_ICONS, PROBE_HARNESS_LOGIN, VERIFY_HARNESS_PROFILE -> OnboardingAspect.HARNESSES;
                case PROBE_HARNESS_MODELS, MODEL_ADVICE -> OnboardingAspect.MODELS;
                case CHECK_CREDENTIAL_STORE -> OnboardingAspect.CREDENTIALS;
                case SCAN_SPEECH_MODEL, TRANSCRIBE_BROWSER, TRANSCRIBE_PROVIDER -> OnboardingAspect.ROLES;
                case SCAN_PROVIDERS, VERIFY_PROVIDERS -> OnboardingAspect.PROVIDERS;
                default -> null;
            };
            if (aspect != null) {
                return MessageCatalogue.format(locale, "operator.consents.step_numbered", Map.of(
                                    "step", aspect.step(),
                                    "total", OnboardingAspect.values().length,
                                    "name", MessageCatalogue.format(locale, aspect.stepNameKey(), Map.of())));
            }
            return switch (kind) {
                case INSPECT_CHECKOUT, RUN_CHECKOUT_SCRIPTS, MODEL_COST -> MessageCatalogue.format(locale,
                                    "operator.consents.step.project", Map.of());
                case AUTO_RUN -> MessageCatalogue.format(locale, "operator.consents.step.auto_run", Map.of());
                default -> MessageCatalogue.format(locale, "operator.consents.step.check_updates", Map.of());
            };
        }

        private boolean confirmWithdraw(PrintWriter out, String locale) throws IOException {
            var keep = MessageCatalogue.format(locale, "operator.consents.keep_prompt", Map.of());
            try (var lease = context.openTerminal()) {
                var reader = LineReaderBuilder.builder().terminal(lease.terminal()).build();
                while (true) {
                    String line;
                    try {
                        line = reader.readLine(AsciiOutput.text(context,
                                            MessageCatalogue.format(locale,
                                                                "operator.consents.withdraw_confirm_prompt", Map.of())));
                    } catch (EndOfFileException _) {
                        line = null;
                    }
                    if (line == null) {
                        return false;
                    }
                    var answer = line.trim();
                    if (answer.isEmpty()) {
                        return true;
                    }
                    if (keep.equalsIgnoreCase(answer) || "k".equalsIgnoreCase(answer)
                                        || "keep".equalsIgnoreCase(answer) || "behalten".equalsIgnoreCase(answer)
                                        || "b".equalsIgnoreCase(answer) || ChoicePrompt.isLeave(locale, answer)) {
                        return false;
                    }
                    if ("?".equals(answer)) {
                        out.println(MessageCatalogue.format(locale, "operator.consents.withdraw_confirm_help",
                                            Map.of()));
                        out.flush();
                        continue;
                    }
                    out.println(MessageCatalogue.format(locale, NOT_OFFERED, Map.of(
                                        INPUT, OutputSafety.stripControlSequences(answer),
                                        OFFERED, MessageCatalogue.format(locale,
                                                            "operator.consents.withdraw_confirm_offered", Map.of()))));
                    out.flush();
                }
            }
        }

        private void interact(PrintWriter out, String locale, MachineSettingsRecord settings) throws IOException {
            var current = settings;
            boolean first = true;
            try (var lease = context.openTerminal()) {
                var reader = LineReaderBuilder.builder().terminal(lease.terminal()).build();
                while (true) {
                    if (!first) {
                        printConsents(out, locale, current.consents());
                        out.println();
                        out.println(MessageCatalogue.format(locale, "operator.consents.asked_again", Map.of()));
                    }
                    first = false;
                    if (current.consents().isEmpty()) {
                        out.println(MessageCatalogue.format(locale, CONSENTS_NONE, Map.of()));
                        out.flush();
                        return;
                    }
                    out.flush();
                    var line = readConsentLine(out, locale, reader, current.consents().size());
                    if (line == null || leaves(locale, line.trim())) {
                        return;
                    }
                    var updated = answerConsent(out, locale, line.trim(), current);
                    if (updated != null) {
                        current = updated;
                    }
                }
            }
        }

        private @Nullable MachineSettingsRecord answerConsent(PrintWriter out, String locale, String trimmed,
                            MachineSettingsRecord current) throws IOException {
            if ("?".equals(trimmed)) {
                out.println(MessageCatalogue.format(locale, NO_EXPLANATION, Map.of()));
                out.flush();
                return null;
            }
            var choice = choiceNumber(trimmed);
            if (choice >= 1 && choice <= current.consents().size()) {
                withdraw(out, locale, current, current.consents().get(choice - 1));
                return new ConfigCommand(context).readSettings();
            }
            printMenuRefusal(out, locale, trimmed, current.consents().size());
            return null;
        }

        private @Nullable String readConsentLine(PrintWriter out, String locale,
                            LineReader reader, int size) {
            try {
                return reader.readLine(AsciiOutput.text(context,
                                    MessageCatalogue.format(locale, "operator.consents.withdraw_prompt",
                                                        Map.of(RANGE, "1-" + size))
                                                        + "   " + ChoicePrompt.leaveKey(locale) + ") "
                                                        + MessageCatalogue.format(locale,
                                                        "operator.consents.quit", Map.of())
                                                        + "   ?   " + Glyphs.CHEVRON + " "));
            } catch (EndOfFileException _) {
                return null;
            }
        }
    }

    @Command(name = "documents", description = "Configures documents mode.")
    @OperatorVerb
    static final class DocumentsCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Option(names = "--mode", description = "Mode: copy, move, ask")
        @Nullable
        String mode;

        @Option(names = {"-y", "--yes"}, description = "Apply again on a conflict with the current value")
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
                err.println(MessageCatalogue.format(locale, "operator.config.documents_unavailable",
                                    Map.of(REASON, refusal.message(locale))));
                err.flush();
                return refusal.exitCode();
            }
            var chosen = mode;
            printChoice(out, locale, settings.documentsMode());
            if (chosen == null || chosen.isBlank()) {
                chosen = readChoice(out, locale, settings.documentsMode());
                if (chosen == null) {
                    out.println(MessageCatalogue.format(locale, "operator.config.documents_unchanged", Map.of()));
                    out.flush();
                    return 0;
                }
            }
            if (!yes && context.isInteractiveTerminal() && !confirmApply(out, locale, chosen)) {
                out.println(MessageCatalogue.format(locale, "operator.config.documents_unchanged", Map.of()));
                out.flush();
                return 0;
            }
            return apply(out, locale, settings, chosen);
        }

        private void printChoice(PrintWriter out, String locale, DocumentsMode current) {
            out.println(MessageCatalogue.format(locale, "onboard.settings.documents.title", Map.of()));
            int idx = 1;
            for (var candidate : DocumentsMode.values()) {
                var name = MessageCatalogue.format(locale,
                                    DOCUMENTS_TEXT_PREFIX + candidate.wireValue(), Map.of());
                var text = MessageCatalogue.format(locale,
                                    DOCUMENTS_TEXT_PREFIX + candidate.wireValue() + "_text", Map.of());
                out.println(MessageCatalogue.format(locale, "onboard.settings.documents.row",
                                    Map.of(INDEX, idx++, "name", name, "text", text))
                                    + (candidate == current ? " " + Glyphs.ARROW_LEFT : ""));
            }
            out.flush();
        }

        private boolean confirmApply(PrintWriter out, String locale, String wireMode) throws IOException {
            var modeName = MessageCatalogue.format(locale, DOCUMENTS_TEXT_PREFIX + wireMode, Map.of());
            var optional = openTerminalOrNull();
            if (optional.isEmpty()) {
                return false;
            }
            try (var lease = optional.get()) {
                var reader = LineReaderBuilder.builder().terminal(lease.terminal()).build();
                while (true) {
                    out.print(AsciiOutput.text(context,
                                        MessageCatalogue.format(locale, "operator.config.documents_confirm",
                                                            Map.of("mode", modeName))));
                    out.flush();
                    var line = readDocumentsLine(reader);
                    if (line == null) {
                        return false;
                    }
                    var answer = line.trim();
                    if (answer.isEmpty()) {
                        return true;
                    }
                    if (isBackAnswer(answer)) {
                        return false;
                    }
                    handleConfirmRetry(out, locale, answer);
                }
            }
        }

        private void handleConfirmRetry(PrintWriter out, String locale, String answer) {
            if ("?".equals(answer)) {
                out.println(MessageCatalogue.format(locale, "operator.config.documents_help", Map.of()));
            } else {
                out.println(MessageCatalogue.format(locale, NOT_OFFERED, Map.of(
                                    INPUT, OutputSafety.stripControlSequences(answer),
                                    OFFERED, MessageCatalogue.format(locale,
                                                        "operator.config.documents_confirm_offered", Map.of()))));
            }
            out.flush();
        }

        private static boolean isBackAnswer(String answer) {
            if ("b".equalsIgnoreCase(answer) || "back".equalsIgnoreCase(answer)) {
                return true;
            }
            return "zur\u00fcck".equalsIgnoreCase(answer) || "zurueck".equalsIgnoreCase(answer);
        }

        private @Nullable String readDocumentsLine(LineReader reader) {
            try {
                return reader.readLine("");
            } catch (EndOfFileException _) {
                return null;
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

        private static String otherNumbers(DocumentsMode current) {
            var values = DocumentsMode.values();
            var numbers = new ArrayList<Integer>();
            for (int index = 0; index < values.length; index++) {
                if (values[index] != current) {
                    numbers.add(index + 1);
                }
            }
            if (numbers.size() == 2 && numbers.get(1) == numbers.get(0) + 1) {
                return numbers.get(0) + "-" + numbers.get(1);
            }
            return numbers.stream().map(String::valueOf).reduce((a, b) -> a + ", " + b).orElse("");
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
                var reader = LineReaderBuilder.builder().terminal(lease.terminal()).build();
                var other = otherNumbers(current);
                var values = DocumentsMode.values();
                while (true) {
                    var answer = readDocumentsAnswer(out, locale, reader, other);
                    if (answer == null) {
                        return null;
                    }
                    var choice = choiceNumber(answer);
                    if (choice >= 1 && choice <= values.length) {
                        return values[choice - 1] == current ? null : values[choice - 1].wireValue();
                    }
                    printDocumentsRefusal(out, locale, answer, other);
                }
            }
        }

        private @Nullable String readDocumentsAnswer(PrintWriter out, String locale,
                            LineReader reader, String other) {
            while (true) {
                out.print(AsciiOutput.text(context,
                                    MessageCatalogue.format(locale, "operator.config.documents_prompt",
                                                        Map.of("other", other))));
                out.flush();
                var line = readDocumentsLine(reader);
                if (line == null || line.isBlank()) {
                    return null;
                }
                var answer = line.trim();
                if (!"?".equals(answer)) {
                    return answer;
                }
                out.println(MessageCatalogue.format(locale, NO_EXPLANATION, Map.of()));
                out.flush();
            }
        }

        private static void printDocumentsRefusal(PrintWriter out, String locale, String answer, String other) {
            out.println(MessageCatalogue.format(locale, NOT_OFFERED, Map.of(
                                INPUT, OutputSafety.stripControlSequences(answer),
                                OFFERED, "other: " + other)));
            out.flush();
        }

        private int apply(PrintWriter out, String locale, MachineSettingsRecord settings, String value)
                            throws IOException {
            var request = new MachineSettingsUpdateRequest("documents_mode", value, settings.revision());
            var response = context.runtime(true).send(HttpRequest.json("PUT", MACHINE_SETTINGS_PATH, request.toJson()));
            if (response.status() == 409) {
                var conflict = MachineSettingsUpdateResult.fromJson(response.bodyText());
                out.println(MessageCatalogue.format(locale, "web.settings.conflict.refused",
                                    Map.of(VALUE, Objects.toString(conflict.currentValue(), ""))));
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
                out.println(MessageCatalogue.format(locale, "onboard.settings.documents.done", Map.of("mode", value)));
                out.flush();
                return 0;
            }
            out.flush();
            throw new OperatorRefusedException(CONFIG_VERB, response);
        }

        private boolean confirmRetry(String locale) throws IOException {
            return applyAgain(context, spec.commandLine().getOut(), locale);
        }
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
     * @param err the verb's error output
     * @return the exit code of a verb that combined {@code --plan} with other options
     */
    private static int exclusive(OperatorContext context, PrintWriter err) {
        return refuse(err, MessageCatalogue.format(context.clientEnvironment().locale(),
                            "operator.actions.plan_option_exclusive", Map.of()));
    }
}

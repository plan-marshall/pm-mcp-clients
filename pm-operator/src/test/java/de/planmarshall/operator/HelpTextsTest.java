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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import de.planmarshall.api.message.MessageCatalogue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import picocli.CommandLine;
import picocli.CommandLine.Model.ArgSpec;
import picocli.CommandLine.Model.OptionSpec;

/**
 * What the help of every verb says (CR2-265, CR2-350): one sentence for {@code --no-input}, no
 * internal code, no description that only repeats the name, the allowed values where an option has a
 * closed or a listed set, and no level an aspect does not have.
 */
@DisplayName("the texts of the help")
class HelpTextsTest {

    /** The one sentence of {@code --no-input} ({@code 01-commands.adoc}); a verb may say what it does instead of stopping. */
    private static final String NO_INPUT_START = "Never ask; ";

    /** A use-case or requirement id, which means nothing to the operator. */
    private static final Pattern INTERNAL_CODE = Pattern.compile("\\b(?:UC|CLI|PM)-[A-Z]+-[0-9]+");

    @TempDir
    Path tempDir;

    private record Verb(String path, CommandLine commandLine) {
    }

    private CommandLine root() {
        var environment = new HashMap<>(Map.of("LANG", "en_US.UTF-8", "PATH", "/usr/bin:/bin"));
        var context = new OperatorContext(environment, tempDir, false, ClientEnvironment.capture(environment), null, null);
        return PmOperator.rootCommandLine(context, new PrintWriter(new StringWriter(), true),
                            new PrintWriter(new StringWriter(), true));
    }

    private List<Verb> verbs() {
        var verbs = new ArrayList<Verb>();
        collect("pm-operator", root(), verbs);
        return verbs;
    }

    private static void collect(String path, CommandLine commandLine, List<Verb> verbs) {
        verbs.add(new Verb(path, commandLine));
        commandLine.getSubcommands().forEach((name, sub) -> {
            // An alias names the same command a second time.
            if (name.equals(sub.getCommandName())) {
                collect(path + " " + name, sub, verbs);
            }
        });
    }

    private static String description(ArgSpec arg) {
        return String.join(" ", arg.description());
    }

    private static String letters(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private String usage(String... path) {
        var commandLine = root();
        for (var verb : path) {
            commandLine = commandLine.getSubcommands().get(verb);
        }
        var out = new StringWriter();
        commandLine.usage(new PrintWriter(out, true));
        return out.toString().replaceAll("\\s+", " ");
    }

    @Test
    @DisplayName("plan --watch does not promise to follow the plan, which it prints once")
    void planWatchPromisesNoRepetition() {
        var text = description(root().getSubcommands().get("plan").getCommandSpec().findOption("--watch"));

        assertEquals("Print the plan once into the scrollback; it is not followed yet", text);
    }

    @Test
    @DisplayName("--no-input is described by one sentence in every verb")
    void noInputHasOneSentence() {
        var other = new ArrayList<String>();
        for (var verb : verbs()) {
            var option = verb.commandLine().getCommandSpec().findOption("--no-input");
            if (option != null && !description(option).startsWith(NO_INPUT_START)) {
                other.add(verb.path() + ": " + description(option));
            }
        }

        assertEquals(List.of(), other);
    }

    @Test
    @DisplayName("no description of a verb, an option or a parameter carries an internal code")
    void noInternalCode() {
        var coded = new ArrayList<String>();
        for (var verb : verbs()) {
            var spec = verb.commandLine().getCommandSpec();
            var texts = new ArrayList<String>(List.of(spec.usageMessage().description()));
            spec.args().forEach(arg -> texts.add(description(arg)));
            texts.stream().filter(text -> INTERNAL_CODE.matcher(text).find())
                                .forEach(text -> coded.add(verb.path() + ": " + text));
        }

        assertEquals(List.of(), coded);
    }

    @Test
    @DisplayName("no description only repeats the name: each says what the value is in at least three words")
    void noDescriptionRepeatsTheName() {
        var bare = new ArrayList<String>();
        for (var verb : verbs()) {
            for (var arg : verb.commandLine().getCommandSpec().args()) {
                var text = description(arg);
                var name = arg instanceof OptionSpec option ? option.longestName() : arg.paramLabel();
                if (!arg.hidden() && (text.isBlank() || text.trim().split("\\s+").length < 3
                                    || letters(text).equals(letters(name)) || letters(text).equals(letters(arg.paramLabel())))) {
                    bare.add(verb.path() + " " + name + ": " + text);
                }
            }
        }

        assertEquals(List.of(), bare);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
                        "operator.option.project|as `projects` shows it; . for the one of this folder, ? to choose",
                        "epic.option.project|as `projects` shows it; . for the one of this folder, ? to choose",
                        "operator.option.watch|until Ctrl+C",
                        "operator.add.option.issue|as URL or number; repeat the option for several",
                        "operator.add.option.copy|Excludes --move",
                        "operator.add.option.move|Excludes --copy",
                        "operator.add.option.entry|instead of starting a new one"})
    @DisplayName("an option several verbs share is described by what it takes or does, never by its name in other words")
    void sharedOptionsSayWhatTheyTake(String key, String expected) {
        var texts = verbs().stream().flatMap(verb -> verb.commandLine().getCommandSpec().options().stream())
                            .filter(option -> key.equals(option.descriptionKey())).map(HelpTextsTest::description).toList();

        assertAll(
                            () -> assertTrue(texts.size() > 1, "several verbs share the option: " + texts),
                            () -> assertEquals(List.of(), texts.stream().filter(text -> !text.contains(expected)).toList()));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"en", "de"})
    @DisplayName("a catalogue text that names every value of a closed set takes them from the set")
    void closedSetsAreNotCopied(String language) {
        var bundle = MessageCatalogue.resourceBundle(language);
        var copied = new ArrayList<String>();
        for (var verb : verbs()) {
            for (var arg : verb.commandLine().getCommandSpec().args()) {
                var key = arg.descriptionKey();
                if (key != null && !key.isBlank() && arg.completionCandidates() != null) {
                    var text = bundle.getString(key);
                    var values = new ArrayList<String>();
                    arg.completionCandidates().forEach(values::add);
                    if (values.stream().allMatch(text::contains)) {
                        copied.add(verb.path() + ": " + text);
                    }
                }
            }
        }

        assertEquals(List.of(), copied);
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({"web devices, list, listener-off", "epic instruct, edit, rewrite"})
    @DisplayName("the help shows the values of a set it takes from the code")
    void closedSetsAreShown(String verb, String first, String last) {
        var help = usage(verb.split(" "));

        assertAll(
                            () -> assertTrue(help.contains(first + ", "), help),
                            () -> assertTrue(help.contains(last), help),
                            () -> assertFalse(help.contains("COMPLETION-CANDIDATES"), help));
    }

    @ParameterizedTest(name = "config {0}")
    @ValueSource(strings = {"harnesses", "credentials"})
    @DisplayName("an aspect with the machine level only offers no --project in its help, and still reads it to refuse it")
    void noLevelTheAspectLacks(String aspect) {
        var help = usage("config", aspect);
        var option = root().getSubcommands().get("config").getSubcommands().get(aspect).getCommandSpec()
                            .findOption("--project");

        assertAll(
                            () -> assertFalse(help.contains("--project"), help),
                            () -> assertTrue(option != null && option.hidden(), "the option stays, hidden, for the refusal"));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = '|', value = {
                        "config language|--interface|en or de",
                        "config language|--model|same, or a locale such as en or de",
                        "config harnesses|--add|claude, opencode, codex or antigravity",
                        "config harnesses|--default|config harnesses",
                        "config harnesses|--consent|the kind the stopped run names",
                        "config models|--allow|<harness>:<model>",
                        "config providers|--use|config providers",
                        "config consents|--withdraw|config consents",
                        "config credentials|--store|os or file",
                        "config show|--project|projects",
                        "roles show|<role>|roles list",
                        "answer|--action|answer, later or withdraw; for a waiver: waive, decline or later",
                        "project release|<projectId>|projects",
                        "cleanup|--yes|--delete and of --release --all",
                        "credentials rotate|<key>|as `config` lists it",
                        "recipe run|--source|a file or a directory"})
    @DisplayName("an option with a set of values names them, or the command that lists them")
    void namesTheValues(String verb, String name, String expected) {
        var commandLine = root();
        for (var word : verb.split(" ")) {
            commandLine = commandLine.getSubcommands().get(word);
        }
        var spec = commandLine.getCommandSpec();
        var arg = name.startsWith("--") ? spec.findOption(name)
                            : spec.positionalParameters().stream().filter(p -> name.equals(p.paramLabel())).findFirst()
                            .orElse(null);

        assertTrue(arg != null && description(arg).contains(expected),
                            verb + " " + name + ": " + (arg == null ? "no such argument" : description(arg)));
    }
}

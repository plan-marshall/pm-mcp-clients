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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import picocli.CommandLine;

/**
 * The German help of {@code pm-operator}: the command's description, the standard help options the
 * mixin adds, and a subcommand's own description come from the German catalogue, never from a
 * literal in the sources or from Picocli's English defaults (finding F4, {@code CLI-CC-V-01}).
 */
@DisplayName("the German help of pm-operator")
class GermanHelpTest {

    /** The German texts the catalogue carries; the contract expectation, stated literally. */
    private static final String DESCRIPTION_DE = "Operator-Kommandozeile von PM-MCP.";
    private static final String HELP_DE = "Zeigt diesen Hilfetext an und beendet das Programm.";
    private static final String VERSION_DE = "Gibt Versionsinformationen aus und beendet das Programm.";
    private static final String STATUS_DE = "Zeigt den Runtime-Status; startet die Runtime nie.";

    /** The English texts that must not reach a German terminal. */
    private static final String DESCRIPTION_EN = "Operator command line of PM-MCP.";
    private static final String HELP_EN = "Show this help message and exit.";
    private static final String VERSION_EN = "Print version information and exit.";

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("the root -h names the description, the help option and the version option in German")
    void rootHelpIsGerman() {
        var out = new StringWriter();
        var err = new StringWriter();

        var code = PmOperator.execute(context(), new PrintWriter(out, true), new PrintWriter(err, true), "-h");

        var help = flat(out.toString());
        assertAll(
                            () -> assertEquals(0, code, help + err),
                            () -> assertTrue(help.contains(DESCRIPTION_DE), help),
                            () -> assertTrue(help.contains(HELP_DE), help),
                            () -> assertTrue(help.contains(VERSION_DE), help),
                            () -> assertTrue(help.contains(STATUS_DE),
                                                "a subcommand's own catalogue key still resolves: " + help),
                            () -> assertFalse(help.contains(DESCRIPTION_EN), help),
                            () -> assertFalse(help.contains(HELP_EN), help),
                            () -> assertFalse(help.contains(VERSION_EN), help));
    }

    @Test
    @DisplayName("a subcommand's own help names it in German, never in its English literal")
    void subcommandHelpIsGerman() {
        var out = new StringWriter();
        var commandLine = PmOperator.rootCommandLine(context(), new PrintWriter(out, true),
                            new PrintWriter(new StringWriter(), true));

        commandLine.getSubcommands().get("status").usage(new PrintWriter(out, true));

        var help = flat(out.toString());
        assertAll(
                            () -> assertTrue(help.contains(STATUS_DE), help),
                            () -> assertFalse(help.contains("Shows the runtime status; never starts the runtime."),
                                                help));
    }

    @Test
    @DisplayName("the catalogue verb's help names it in German")
    void catalogueHelpIsGerman() {
        var out = new StringWriter();
        var commandLine = PmOperator.rootCommandLine(context(), new PrintWriter(out, true),
                            new PrintWriter(new StringWriter(), true));

        commandLine.getSubcommands().get("catalogue").usage(new PrintWriter(out, true));

        var help = flat(out.toString());
        assertAll(
                            () -> assertTrue(help.contains("Ändert Katalog-Einträge"), help),
                            () -> assertFalse(help.contains("Changes catalogue records"), help));
    }

    @Test
    @DisplayName("no English text of the catalogue's own contract reaches the German help outside the glossary")
    void noEnglishTextOutsideTheGlossary() {
        var out = new StringWriter();
        PmOperator.execute(context(), new PrintWriter(out, true), new PrintWriter(new StringWriter(), true), "-h");

        var help = flat(out.toString());
        assertAll(
                            () -> assertFalse(help.contains("Show this help"), help),
                            () -> assertFalse(help.contains("Print version information"), help),
                            () -> assertFalse(help.contains("Operator command line"), help));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"web", "runtime", "epic"})
    @DisplayName("every option and parameter of web, runtime and epic and of their sub-verbs has a German text (R3-m6)")
    void optionsOfTheSubVerbsAreGerman(String group) {
        var german = PmOperator.rootCommandLine(context(), new PrintWriter(new StringWriter(), true),
                            new PrintWriter(new StringWriter(), true)).getSubcommands().get(group);
        var english = PmOperator.rootCommandLine(context("en_US.UTF-8"), new PrintWriter(new StringWriter(), true),
                            new PrintWriter(new StringWriter(), true)).getSubcommands().get(group);

        var untranslated = new ArrayList<String>();
        addUntranslated(untranslated, group, german, english);
        german.getSubcommands().forEach((name, verb) -> addUntranslated(untranslated, group + " " + name, verb,
                            english.getSubcommands().get(name)));

        assertEquals(List.of(), untranslated);
    }

    private static void addUntranslated(List<String> untranslated, String verb, CommandLine german, CommandLine english) {
        var englishArgs = english.getCommandSpec().args();
        var germanArgs = german.getCommandSpec().args();
        for (int index = 0; index < germanArgs.size(); index++) {
            var arg = germanArgs.get(index);
            var text = String.join(" ", arg.description());
            if (!arg.hidden() && text.equals(String.join(" ", englishArgs.get(index).description()))) {
                untranslated.add(verb + " " + arg.paramLabel() + ": " + text);
            }
        }
    }

    @Test
    @DisplayName("an option several verbs share has its German text in every one of them")
    void sharedOptionsAreGerman() {
        var english = optionsByKey(context("en_US.UTF-8"));
        var german = optionsByKey(context());

        var untranslated = new ArrayList<String>();
        german.forEach((key, texts) -> {
            var englishTexts = english.get(key);
            for (int index = 0; index < texts.size(); index++) {
                if (texts.size() > 1 && texts.get(index).equals(englishTexts.get(index))) {
                    untranslated.add(key + ": " + texts.get(index));
                }
            }
        });

        assertAll(
                            () -> assertTrue(german.getOrDefault(HelpTexts.PROJECT_OPTION_KEY, List.of()).size() > 1, german.toString()),
                            () -> assertTrue(german.getOrDefault(HelpTexts.WATCH_VIEW_KEY, List.of()).size() > 1, german.toString()),
                            () -> assertEquals(List.of(), untranslated));
    }

    /** @return the descriptions of every option of every verb that names a catalogue key, by that key */
    private static Map<String, List<String>> optionsByKey(OperatorContext context) {
        var texts = new TreeMap<String, List<String>>();
        collect(PmOperator.rootCommandLine(context, new PrintWriter(new StringWriter(), true),
                            new PrintWriter(new StringWriter(), true)), texts);
        return texts;
    }

    private static void collect(CommandLine verb, Map<String, List<String>> texts) {
        for (var option : verb.getCommandSpec().options()) {
            if (option.descriptionKey() != null && !option.descriptionKey().isBlank()) {
                texts.computeIfAbsent(option.descriptionKey(), _ -> new ArrayList<>())
                                    .add(String.join(" ", option.description()));
            }
        }
        verb.getSubcommands().values().forEach(sub -> collect(sub, texts));
    }

    @Test
    @DisplayName("every option and parameter of the sub-verbs of plan has a German text (CR2-118)")
    void optionsOfThePlanVerbsAreGerman() {
        var german = PmOperator.rootCommandLine(context(), new PrintWriter(new StringWriter(), true),
                            new PrintWriter(new StringWriter(), true)).getSubcommands().get("plan");
        var english = PmOperator.rootCommandLine(context("en_US.UTF-8"), new PrintWriter(new StringWriter(), true),
                            new PrintWriter(new StringWriter(), true)).getSubcommands().get("plan");

        var untranslated = new ArrayList<String>();
        german.getSubcommands().forEach((name, verb) -> {
            var englishArgs = english.getSubcommands().get(name).getCommandSpec().args();
            var germanArgs = verb.getCommandSpec().args();
            for (int index = 0; index < germanArgs.size(); index++) {
                var arg = germanArgs.get(index);
                var text = String.join(" ", arg.description());
                if (!arg.hidden() && text.equals(String.join(" ", englishArgs.get(index).description()))) {
                    untranslated.add("plan " + name + " " + arg.paramLabel() + ": " + text);
                }
            }
        });
        var pause = german.getSubcommands().get("pause").getCommandSpec();

        assertAll(
                            () -> assertEquals(List.of(), untranslated),
                            () -> assertEquals("Pausiert, wenn die laufende Aufgabe fertig ist",
                                                String.join(" ", pause.findOption("--after-task").description())),
                            () -> assertEquals("Fragt nie; h\u00e4lt bei der ersten Wahl an, die fehlt (Exit-Code 3)",
                                                String.join(" ", pause.findOption("--no-input").description())));
    }

    private OperatorContext context() {
        return context("de_DE.UTF-8");
    }

    private OperatorContext context(String language) {
        var environment = new HashMap<>(Map.of("LANG", language, "PATH", "/usr/bin:/bin"));
        return new OperatorContext(environment, tempDir, false, ClientEnvironment.capture(environment), null, null);
    }

    /** @return the text with every run of blanks as one space, so a wrapped line reads whole */
    private static String flat(String text) {
        return text.replaceAll("\\s+", " ");
    }
}

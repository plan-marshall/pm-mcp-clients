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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The help is drawn by one explicit colour scheme (CR2-211, CR2-383): command and option names are
 * bold, no text run carries a colour, {@code NO_COLOR} has nothing to drop and keeps the bold, and a
 * terminal without attributes gets none ({@code 03-dialogues.adoc}, The Terminal Itself).
 */
@DisplayName("the weight and colour of the help")
class HelpStyleTest {

    private static final String BOLD = "\u001b[1m";

    @TempDir
    Path tempDir;

    private String help(Map<String, String> extra, boolean interactive, String... verbs) {
        var environment = new HashMap<>(Map.of("LANG", "en_US.UTF-8", "TERM", "xterm-256color", "PATH", "/usr/bin:/bin"));
        environment.putAll(extra);
        var context = new OperatorContext(environment, tempDir, interactive, ClientEnvironment.capture(environment),
                            null, null);
        var out = new StringWriter();
        var commandLine = PmOperator.rootCommandLine(context, new PrintWriter(out, true),
                            new PrintWriter(new StringWriter(), true));
        for (var verb : verbs) {
            commandLine = commandLine.getSubcommands().get(verb);
        }
        commandLine.usage(new PrintWriter(out, true));
        return out.toString();
    }

    @ParameterizedTest(name = "NO_COLOR={0}")
    @ValueSource(strings = {"", "1"})
    @DisplayName("command names and option names are bold, with and without NO_COLOR, and nothing is coloured")
    void namesAreBoldAndNothingIsColoured(String noColor) {
        var help = help(noColor.isEmpty() ? Map.of() : Map.of("NO_COLOR", noColor), true, "roles", "qualify");
        var group = help(noColor.isEmpty() ? Map.of() : Map.of("NO_COLOR", noColor), true, "roles");

        assertAll(
                            () -> assertTrue(help.contains(BOLD + "--project"), "the option name is bold: " + help),
                            () -> assertTrue(group.contains(BOLD + "qualify"), "the command name is bold: " + group),
                            () -> assertFalse(TestText.coloured(help), "no colour in the help: " + help),
                            () -> assertFalse(TestText.coloured(group), "no colour in the help: " + group));
    }

    @Test
    @DisplayName("a terminal without attributes and a pipe get no sequence at all")
    void noSequenceWithoutAttributes() {
        var dumb = help(Map.of("TERM", "dumb"), true, "roles", "qualify");
        var piped = help(Map.of(), false, "roles", "qualify");

        assertAll(
                            () -> assertFalse(dumb.contains("\u001b["), dumb),
                            () -> assertFalse(piped.contains("\u001b["), piped));
    }
}

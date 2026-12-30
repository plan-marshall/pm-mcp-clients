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

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Writes a command where the person is: the catalogue names every command as one shell command,
 * {@code pm-operator <verb>}, and inside the console the same verb is typed without the program
 * name ({@code doc/design/terminal-client/01-commands.adoc}, the console). An option of the program
 * itself, such as {@code pm-operator --version}, keeps the program name everywhere: the console has
 * no such line.
 */
final class CommandWords {

    private static final String PROGRAM = "pm-operator";
    private static final Pattern PROGRAM_BEFORE_A_VERB = Pattern.compile(PROGRAM + " (?=[a-z])");

    private CommandWords() {
    }

    /**
     * @param context the operator context, which knows whether the console is open
     * @param text    a text of the catalogue that names commands as shell commands
     * @return the text as it is typed here: unchanged for a shell command, without the program name
     *         before each verb inside the console
     */
    static String here(OperatorContext context, String text) {
        return here(context, text, List.of());
    }

    /**
     * Writes a text of the catalogue that already holds its values. What the catalogue names is a
     * command; what the operator typed or the runtime said is not, and stays as it came, also where
     * it holds the program's name ({@code 03-dialogues.adoc#refusals}: the id as typed).
     *
     * @param context the operator context, which knows whether the console is open
     * @param text    a text of the catalogue that names commands as shell commands
     * @param values  the values the text was given, as they stand in it
     * @return the text as it is typed here, every value unchanged
     */
    static String here(OperatorContext context, String text, Collection<String> values) {
        if (!context.isConsoleActive()) {
            return text;
        }
        // The longest value first, so that a value inside another one is not taken out of it.
        var kept = values.stream().filter(value -> value.contains(PROGRAM)).distinct()
                            .sorted(Comparator.comparingInt(String::length).reversed()).toList();
        var shielded = text;
        for (int index = 0; index < kept.size(); index++) {
            shielded = shielded.replace(kept.get(index), mark(index));
        }
        var here = PROGRAM_BEFORE_A_VERB.matcher(shielded).replaceAll("");
        for (int index = 0; index < kept.size(); index++) {
            here = here.replace(mark(index), kept.get(index));
        }
        return here;
    }

    /** @return what stands for a value while the commands are rewritten: no printed text holds a NUL */
    private static String mark(int index) {
        return "\u0000" + index + "\u0000";
    }
}

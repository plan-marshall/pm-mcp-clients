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

import java.util.regex.Pattern;

/**
 * Writes a command where the person is: the catalogue names every command as one shell command,
 * {@code pm-operator <verb>}, and inside the console the same verb is typed without the program
 * name ({@code doc/design/terminal-client/01-commands.adoc}, the console). An option of the program
 * itself, such as {@code pm-operator --version}, keeps the program name everywhere: the console has
 * no such line.
 */
final class CommandWords {

    private static final Pattern PROGRAM_BEFORE_A_VERB = Pattern.compile("pm-operator (?=[a-z])");

    private CommandWords() {
    }

    /**
     * @param context the operator context, which knows whether the console is open
     * @param text    a text of the catalogue that names commands as shell commands
     * @return the text as it is typed here: unchanged for a shell command, without the program name
     *         before each verb inside the console
     */
    static String here(OperatorContext context, String text) {
        return context.isConsoleActive() ? PROGRAM_BEFORE_A_VERB.matcher(text).replaceAll("") : text;
    }
}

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

import org.jspecify.annotations.Nullable;

/**
 * Output safety utility stripping ANSI control sequences and non-printable characters
 * to prevent terminal injection. The rule itself lives in {@link TerminalSanitizer}; this is the
 * name the notice and device rendering paths use.
 */
public final class OutputSafety {

    private OutputSafety() {
        // Utility class
    }

    /**
     * Sanitizes untrusted strings before printing to the terminal.
     *
     * @param text the raw string
     * @return sanitized string safe for terminal rendering
     */
    public static String stripControlSequences(@Nullable String text) {
        return TerminalSanitizer.sanitize(text);
    }

    /**
     * Quotes a value for a command the operator copies into a shell.
     *
     * @param value the value
     * @return the value as one word, in which the shell expands nothing
     */
    static String shellQuote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }

    /**
     * Writes a path into a command the operator copies into a shell: a path of plain characters as it is,
     * any other one quoted, and one that starts like an option as a path of the directory.
     *
     * @param path the path, which a model or a repository may have written
     * @return the path as one word that is never read as an option
     */
    static String shellArgument(String path) {
        var clean = stripControlSequences(path);
        var named = clean.startsWith("-") || clean.startsWith("+") ? "./" + clean : clean;
        return named.matches("[\\w./@:+-]+") ? named : shellQuote(named);
    }
}

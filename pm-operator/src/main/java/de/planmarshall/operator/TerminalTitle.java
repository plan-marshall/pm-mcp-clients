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

import java.util.Map;
import java.util.Objects;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

/**
 * Sets the terminal's window title through the operating system command {@code OSC 0}
 * (04-console.adoc#output-safety). The title is never trusted raw: it is neutralized by
 * {@link TerminalSanitizer}, so a text that comes from the runtime — a plan name, a question's
 * summary — cannot terminate the sequence early and inject a command of its own.
 */
public final class TerminalTitle {

    private static final String OSC_SET_TITLE = "\u001B]0;";
    private static final String BEL = "\u0007";

    private TerminalTitle() {
        // Utility class
    }

    /**
     * Sets the terminal window title to a neutralized text.
     *
     * @param terminal the terminal whose window title is set
     * @param title    the raw title, may be {@code null}
     */
    public static void set(Terminal terminal, @Nullable String title) {
        set(terminal, System.getenv(), title);
    }

    /**
     * Sets the terminal window title to a neutralized text, converting glyphs and non-ASCII
     * characters when the environment's locale is not UTF-8.
     *
     * @param terminal    the terminal whose window title is set
     * @param environment the process environment deciding ASCII mode
     * @param title       the raw title, may be {@code null}
     */
    public static void set(Terminal terminal, Map<String, String> environment, @Nullable String title) {
        Objects.requireNonNull(environment, "environment");
        terminal.writer().write(OSC_SET_TITLE
                            + AsciiOutput.text(environment, TerminalSanitizer.sanitizeTitle(title)) + BEL);
        terminal.writer().flush();
    }
}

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
import lombok.experimental.UtilityClass;
import org.jline.terminal.Terminal;

/**
 * Discards what the operator typed before a dialogue opened, so that a stray {@code Enter} cannot
 * take a recommendation ({@code doc/design/terminal-client/04-console.adoc#answering}).
 */
@UtilityClass
class TypedAhead {

    /**
     * How long the next character is waited for: long enough for the terminal's reader thread to hand
     * over what is there already, too short for a key typed at the prompt.
     */
    private static final long WAIT_MILLIS = 20L;

    /**
     * Empties the terminal's input. The terminal is read without its line discipline, so a line that
     * was started and not sent is discarded as well. A dumb terminal is left alone: its input is a
     * pipe or a file, which holds the answers and not what somebody typed too early.
     *
     * @param terminal the terminal the dialogue is about to read
     */
    static void discard(Terminal terminal) {
        if (terminal.getType().startsWith(Terminal.TYPE_DUMB)) {
            return;
        }
        var attributes = terminal.enterRawMode();
        try {
            var reader = terminal.reader();
            var more = true;
            while (more) {
                more = reader.peek(WAIT_MILLIS) >= 0 && reader.read() >= 0;
            }
        } catch (IOException _) {
            // An input that cannot be read holds nothing to discard; the read that follows reports it.
        } finally {
            terminal.setAttributes(attributes);
        }
    }
}

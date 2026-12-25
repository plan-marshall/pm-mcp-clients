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
import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.utils.NonBlockingReader;

/**
 * What the operator typed before a question was printed. The terminal keeps it until the next read,
 * which would take it for the answer: it is discarded before a dialogue opens, so that a stray
 * {@code Enter} cannot take a recommendation
 * ({@code doc/design/terminal-client/04-console.adoc#answering}), and it is kept for the next message
 * where a chat reads a proposal back
 * ({@code doc/design/terminal-client/19-actions.adoc}, <em>A Chat</em>).
 */
@UtilityClass
class TypedAhead {

    /**
     * How long the next character is waited for: long enough for the terminal's reader thread to hand
     * over what is there already, too short for a key typed at the prompt.
     */
    private static final long WAIT_MILLIS = 20L;
    private static final int ESCAPE = 0x1b;
    private static final int BACKSPACE = 0x08;
    private static final int DELETE = 0x7f;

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

    /**
     * Takes what waits in the terminal's input. The interrupt key and the end of input are left there,
     * with everything behind them: the read that follows acts on them. A dumb terminal is left alone, as
     * in {@link #discard(Terminal)}.
     *
     * @param terminal the terminal the dialogue reads
     * @return the lines typed, the last one the part not entered yet, which is empty behind an entered
     *         line; empty when nothing was typed
     */
    static List<String> take(Terminal terminal) {
        if (terminal.getType().startsWith(Terminal.TYPE_DUMB)) {
            return List.of();
        }
        var attributes = terminal.enterRawMode();
        try {
            return take(terminal.reader(), attributes);
        } catch (IOException _) {
            // An input that cannot be read holds nothing to keep; the read that follows reports it.
            return List.of();
        } finally {
            terminal.setAttributes(attributes);
        }
    }

    private static List<String> take(NonBlockingReader input, Attributes attributes) throws IOException {
        var interrupt = attributes.getControlChar(Attributes.ControlChar.VINTR);
        var end = attributes.getControlChar(Attributes.ControlChar.VEOF);
        var lines = new ArrayList<String>();
        var line = new StringBuilder();
        var typed = false;
        var afterReturn = false;
        var key = input.peek(WAIT_MILLIS);
        while (key >= 0 && key != interrupt && key != end) {
            input.read();
            typed = true;
            if (key == '\r' || key == '\n' && !afterReturn) {
                lines.add(line.toString());
                line.setLength(0);
            } else if (key == ESCAPE) {
                skipSequence(input);
            } else if (key == BACKSPACE || key == DELETE) {
                line.setLength(line.isEmpty() ? 0 : line.offsetByCodePoints(line.length(), -1));
            } else if (key >= ' ') {
                line.append((char) key);
            }
            afterReturn = key == '\r';
            key = input.peek(WAIT_MILLIS);
        }
        if (typed) {
            lines.add(line.toString());
        }
        return List.copyOf(lines);
    }

    /** Drops the rest of a key that sends a sequence, such as an arrow key: it is no text. */
    private static void skipSequence(NonBlockingReader input) throws IOException {
        var next = input.peek(WAIT_MILLIS);
        if (next != '[' && next != 'O') {
            return;
        }
        input.read();
        next = input.peek(WAIT_MILLIS);
        while (next >= ' ' && next < '@') {
            input.read();
            next = input.peek(WAIT_MILLIS);
        }
        if (next >= '@') {
            input.read();
        }
    }
}

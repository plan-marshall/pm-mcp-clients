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
public class TypedAhead {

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
    public static void discard(Terminal terminal) {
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
     * @param begun    the part of a line read before and not entered, which what waits goes on with or
     *                 corrects; empty where there is none
     * @return the lines typed, the first one with what was begun before it, the last one the part not
     *         entered yet, which is empty behind an entered line; empty when nothing was typed
     */
    static List<String> take(Terminal terminal, String begun) {
        if (terminal.getType().startsWith(Terminal.TYPE_DUMB)) {
            return List.of();
        }
        var lines = new ArrayList<String>();
        var line = new StringBuilder(begun);
        var attributes = terminal.enterRawMode();
        try {
            if (take(terminal.reader(), attributes, lines, line)) {
                lines.add(line.toString());
            }
        } catch (IOException _) {
            // What was read until then is kept; the read that follows reports the input.
            if (!line.isEmpty()) {
                lines.add(line.toString());
            }
        } finally {
            terminal.setAttributes(attributes);
        }
        return List.copyOf(lines);
    }

    /**
     * @param lines takes the lines entered
     * @param line  takes the part behind them
     * @return whether anything was typed
     */
    private static boolean take(NonBlockingReader input, Attributes attributes, List<String> lines,
                        StringBuilder line) throws IOException {
        var interrupt = attributes.getControlChar(Attributes.ControlChar.VINTR);
        var end = attributes.getControlChar(Attributes.ControlChar.VEOF);
        var typed = false;
        var afterReturn = false;
        var waiting = input.peek(WAIT_MILLIS);
        while (waiting >= 0 && waiting != interrupt && waiting != end) {
            var key = input.read();
            typed = true;
            if (key == '\r' || key == '\n' && !afterReturn) {
                lines.add(line.toString());
                line.setLength(0);
            } else if (key == ESCAPE) {
                skipSequence(input);
            } else if (key == BACKSPACE || key == DELETE) {
                line.setLength(line.isEmpty() ? 0 : line.offsetByCodePoints(line.length(), -1));
            } else if (key >= ' ' || key == '\t') {
                line.append((char) key);
            }
            afterReturn = key == '\r';
            waiting = input.peek(WAIT_MILLIS);
        }
        return typed;
    }

    /** Drops the rest of a key that sends a sequence, such as an arrow key: it is no text. */
    private static void skipSequence(NonBlockingReader input) throws IOException {
        var introducer = input.peek(WAIT_MILLIS);
        if (introducer != '[' && introducer != 'O') {
            return;
        }
        // The parameters lie below '@'; the first character from there on ends the sequence.
        var open = input.read() == introducer;
        while (open && input.peek(WAIT_MILLIS) >= ' ') {
            open = input.read() < '@';
        }
    }
}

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
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;

/**
 * Takes the interrupt key a read left in the terminal's input, so that one {@code Ctrl+C} is
 * handled by one reader ({@code doc/design/terminal-client/04-console.adoc}, <em>Keys of the
 * Console</em>).
 *
 * <p>The line reader reads the system terminal in raw mode, in which the kernel no longer turns
 * {@code Ctrl+C} into a signal. JLine therefore finds the key in the input itself: it raises the
 * interrupt for it, which ends the read that is waiting, and still hands the byte on. When the
 * interrupt ends the read before the byte is taken, the byte stays in the terminal's input, and the
 * next read on the same terminal takes it for a second {@code Ctrl+C}: the decision's chat was left
 * and then the decision, a dialogue was left and then the console's prompt printed its own hint.
 *
 * <p>Whoever goes on reading after an interrupt it has seen calls
 * {@link #takeAfterInterrupt(Terminal)} first; where a dialogue ends and only may have been
 * interrupted, {@link #take(Terminal)} looks for the key. Only the interrupt key is taken; anything
 * else the operator typed ahead stays in the input.
 */
@UtilityClass
class InterruptKey {

    /**
     * How long the key is looked for where a dialogue ends that may not have been interrupted at
     * all: every dialogue pays this wait, so it is short. JLine hands the byte on right after it has
     * raised the interrupt, so the byte is usually there by the time the interrupted read has
     * returned.
     */
    private static final long WAIT_MILLIS = 20L;

    /**
     * How long the key is waited for after an interrupt that was seen. The byte is handed on by
     * another thread than the one the interrupt ends, and on a busy machine that thread is scheduled
     * later than the short wait lasts; the wait ends as soon as the byte is there, so only a terminal
     * that hands no byte on waits it out.
     */
    private static final long AFTER_INTERRUPT_MILLIS = 300L;

    /**
     * Takes the interrupt key when it is the next thing in the terminal's input, where a read may
     * have been interrupted.
     *
     * @param terminal the terminal the dialogue read
     * @return whether an interrupt key was taken
     */
    static boolean take(Terminal terminal) {
        return take(terminal, WAIT_MILLIS);
    }

    /**
     * Takes the interrupt key of an interrupt that was seen, waiting for it where it has not arrived
     * yet.
     *
     * @param terminal the terminal the interrupted read was on
     * @return whether an interrupt key was taken
     */
    static boolean takeAfterInterrupt(Terminal terminal) {
        return take(terminal, AFTER_INTERRUPT_MILLIS);
    }

    private static boolean take(Terminal terminal, long waitMillis) {
        var key = terminal.getAttributes().getControlChar(Attributes.ControlChar.VINTR);
        if (key <= 0) {
            return false;
        }
        try {
            var reader = terminal.reader();
            if (reader.peek(waitMillis) != key) {
                return false;
            }
            reader.read();
            return true;
        } catch (IOException _) {
            // An input that cannot be read holds no key to take; the read that follows reports it.
            return false;
        }
    }
}

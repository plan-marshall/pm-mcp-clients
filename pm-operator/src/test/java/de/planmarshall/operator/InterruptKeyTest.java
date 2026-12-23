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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * The interrupt key a read left in the terminal's input ({@code 04-console.adoc}, <em>Keys of the
 * Console</em>): it is taken, and nothing else is. The cases that need the system terminal, where the
 * key is left behind, are {@code InterruptOnceIT}.
 */
@EnableGeneratorController
@Timeout(30)
@DisplayName("The interrupt key left in the input")
class InterruptKeyTest {

    private static final char CTRL_C = 3;

    @Test
    @DisplayName("is taken when it is next, and what was typed after it stays")
    void takesTheInterruptKeyOnly() throws Exception {
        var typedAhead = Generators.letterStrings(1, 1).next();
        try (var virtual = VirtualScreenTerminal.create(80, 24)) {
            var terminal = rawWithoutSignalKeys(virtual.terminal());
            virtual.type(CTRL_C + typedAhead);

            var taken = InterruptKey.take(terminal);

            assertAll(
                                () -> assertTrue(taken),
                                () -> assertEquals(typedAhead.charAt(0), terminal.reader().read(1_000L))
            );
        }
    }

    @Test
    @DisplayName("is not taken twice: a second Ctrl+C the operator typed stays")
    void takesOneKey() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(80, 24)) {
            var terminal = rawWithoutSignalKeys(virtual.terminal());
            virtual.type(String.valueOf(CTRL_C) + CTRL_C);

            var taken = InterruptKey.take(terminal);

            assertAll(
                                () -> assertTrue(taken),
                                () -> assertEquals(CTRL_C, terminal.reader().read(1_000L))
            );
        }
    }

    @Test
    @DisplayName("leaves another key where it is")
    void leavesAnotherKey() throws Exception {
        var typed = Generators.letterStrings(1, 1).next();
        try (var virtual = VirtualScreenTerminal.create(80, 24)) {
            var terminal = rawWithoutSignalKeys(virtual.terminal());
            virtual.type(typed);

            var taken = InterruptKey.take(terminal);

            assertAll(
                                () -> assertFalse(taken),
                                () -> assertEquals(typed.charAt(0), terminal.reader().read(1_000L))
            );
        }
    }

    @Test
    @DisplayName("takes nothing from an empty input")
    void takesNothingFromAnEmptyInput() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(80, 24)) {
            var terminal = rawWithoutSignalKeys(virtual.terminal());

            assertFalse(InterruptKey.take(terminal));
        }
    }

    @Test
    @DisplayName("takes nothing where the terminal declares no interrupt key")
    void takesNothingWithoutAnInterruptKey() throws Exception {
        var input = new ByteArrayInputStream(new byte[]{CTRL_C});
        try (var terminal = new DumbTerminal("test", "dumb", input, new ByteArrayOutputStream(),
                                 StandardCharsets.UTF_8)) {
            var attributes = terminal.getAttributes();
            attributes.setControlChar(Attributes.ControlChar.VINTR, 0);
            terminal.setAttributes(attributes);

            var taken = InterruptKey.take(terminal);

            assertAll(
                                () -> assertFalse(taken),
                                () -> assertEquals(CTRL_C, terminal.reader().read(1_000L), "the byte was not read")
            );
        }
    }

    @Test
    @DisplayName("takes nothing from an input that cannot be read")
    void takesNothingFromAClosedInput() throws Exception {
        try (var terminal = new DumbTerminal("test", "dumb", new ByteArrayInputStream(new byte[]{CTRL_C}),
                                 new ByteArrayOutputStream(), StandardCharsets.UTF_8)) {
            var attributes = terminal.getAttributes();
            attributes.setControlChar(Attributes.ControlChar.VINTR, CTRL_C);
            attributes.setLocalFlag(Attributes.LocalFlag.ISIG, false);
            terminal.setAttributes(attributes);
            terminal.reader().close();

            assertFalse(InterruptKey.take(terminal));
        }
    }

    /** The terminal as the line reader holds it while it reads: raw, without the kernel's signal keys. */
    private static Terminal rawWithoutSignalKeys(Terminal terminal) {
        terminal.enterRawMode();
        var attributes = terminal.getAttributes();
        attributes.setLocalFlag(Attributes.LocalFlag.ISIG, false);
        terminal.setAttributes(attributes);
        return terminal;
    }
}

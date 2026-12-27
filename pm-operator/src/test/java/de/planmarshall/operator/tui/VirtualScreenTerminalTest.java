/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.tui;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.jline.terminal.Terminal;
import org.jline.utils.AttributedString;
import org.jline.utils.Display;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The test terminal types an answer only to a question that was shown; one that never appears fails the
 * test on its own thread, where the terminal is closed.
 */
@EnableGeneratorController
@Timeout(30)
@DisplayName("VirtualScreenTerminal")
class VirtualScreenTerminalTest {

    private static final int END_OF_INPUT = -1;

    @ParameterizedTest(name = "each line: {0}")
    @ValueSource(booleans = {false, true})
    @DisplayName("types nothing for a text that never appears, ends the input and fails when it is closed")
    void failsWhereTheTextNeverAppears(boolean eachLine) throws Exception {
        var term = VirtualScreenTerminal.create(80, 24, Duration.ofMillis(50));
        var awaited = Generators.letterStrings(6, 12).next();
        var keys = Generators.letterStrings(6, 12).next();

        if (eachLine) {
            term.typeEachOncePrompted(() -> "", awaited, keys + "\n");
        } else {
            term.typeOnceShown(() -> "", awaited, keys + "\n");
        }
        var read = term.terminal().reader().read();

        var failure = assertThrows(AssertionError.class, term::close);
        assertAll(
                            () -> assertEquals(END_OF_INPUT, read, "nothing was typed"),
                            () -> assertTrue(failure.getMessage().contains("\"" + keys), failure.getMessage()),
                            () -> assertTrue(term.isClosed()));
    }

    @Test
    @DisplayName("keys typed ahead wait in the terminal's input once the call returns")
    void typesAhead() throws Exception {
        var keys = Generators.letterStrings(6, 12).next() + "\n";
        try (var term = VirtualScreenTerminal.create(80, 24)) {
            term.typeAhead(keys);

            assertEquals(keys.length(), term.terminal().input().available());
        }
    }

    @ParameterizedTest(name = "as bytes: {0}")
    @ValueSource(booleans = {false, true})
    @DisplayName("a frame is on the screen once it is whole, and not while its first lines arrive")
    void showsWholeFrames(boolean asBytes) throws Exception {
        var line = Generators.letterStrings(30, 40).next();
        var last = Generators.letterStrings(6, 12).next();
        try (var term = VirtualScreenTerminal.create(80, 24)) {
            var terminal = term.terminal();

            for (int row = 0; row < 20; row++) {
                write(terminal, asBytes, line + "\r\n");
            }
            var arrived = term.rawOutput();
            var whileWritten = term.lines();
            write(terminal, asBytes, last);
            if (asBytes) {
                terminal.output().flush();
            } else {
                terminal.flush();
            }
            var whole = term.lines();

            assertAll(
                                () -> assertTrue(arrived.contains(line), "the first lines arrived before the frame ended"),
                                () -> assertFalse(whileWritten.contains(line), "no line of the unfinished frame is shown"),
                                () -> assertTrue(whole.containsAll(List.of(line, last)), whole::toString));
        }
    }

    private static void write(Terminal terminal, boolean asBytes, String text) throws IOException {
        if (asBytes) {
            terminal.output().write(text.getBytes(StandardCharsets.UTF_8));
        } else {
            terminal.writer().print(text);
        }
    }

    @Test
    @DisplayName("a frame the display draws is on the screen without another one after it")
    void showsTheLastFrame() throws Exception {
        var line = Generators.letterStrings(30, 40).next();
        try (var term = VirtualScreenTerminal.create(80, 24)) {
            var display = new Display(term.terminal(), true);
            display.resize(term.terminal());

            display.update(List.of(new AttributedString(line)), 0);

            assertTrue(term.lines().contains(line), () -> term.lines().toString());
        }
    }

    @Test
    @DisplayName("types the keys once the text is shown, and closes without a failure")
    void typesOnceShown() throws Exception {
        var term = VirtualScreenTerminal.create(80, 24);
        var shown = Generators.letterStrings(6, 12).next();
        var keys = Generators.letterStrings(1, 1).next();

        term.typeOnceShown(() -> shown, shown, keys);
        var read = term.terminal().reader().read();
        term.close();

        assertEquals(keys, Character.toString(read));
    }
}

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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Duration;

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

/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.process;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.process.RouteFolds.Line;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("RouteFolds")
class RouteFoldsTest {

    private static String resource() throws IOException {
        try (var input = RouteFolds.class.getResourceAsStream("/route/route-folds.json")) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    @DisplayName("holds the rules of the design: only the place where the plan is, is open at first")
    void table() {
        var table = RouteFolds.TABLE;

        assertAll(
                () -> assertEquals(List.of("init", "refine", "outline", "plan"), table.planningPhases()),
                () -> assertEquals(2, table.oneLineFrom()),
                () -> assertEquals(5, table.shortStepSeconds()),
                () -> assertTrue(table.endsWhenMovedIn()),
                () -> assertEquals(List.of(Line.POSITION), Arrays.stream(Line.values()).filter(table::opens).toList()));
    }

    @ParameterizedTest
    @EnumSource(Line.class)
    @DisplayName("a table that leaves out a line is refused, and the refusal names it")
    void missingLine(Line line) throws IOException {
        var json = resource().replace("\"" + line.wire() + "\"", "\"other\"");

        var refused = assertThrows(JsonFormatException.class, () -> RouteFolds.fromJson(json));

        assertTrue(refused.getMessage().endsWith(" " + line.wire()), refused.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"planning_phases", "one_line_from", "short_step_seconds", "fold_ends_when_the_plan_moves_in"})
    @DisplayName("a table that leaves out a rule is refused")
    void missingRule(String rule) throws IOException {
        var json = resource().replace("\"" + rule + "\"", "\"other\"");

        assertThrows(JsonFormatException.class, () -> RouteFolds.fromJson(json));
    }
}

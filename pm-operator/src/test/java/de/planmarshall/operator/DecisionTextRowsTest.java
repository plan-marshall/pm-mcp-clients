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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import de.planmarshall.operator.tui.TuiLayout;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("The rows of a decision's options")
@EnableGeneratorController
class DecisionTextRowsTest {

    @Test
    @DisplayName("a support that stands below its label is wrapped at the terminal's width")
    void supportBelowTheLabelIsWrapped() {
        var columns = Generators.integers(30, 60).next();
        var label = "1) " + Generators.letterStrings(4, 10).next();
        var words = IntStream.range(0, 14).mapToObj(_ -> Generators.letterStrings(3, 8).next()).toList();
        var support = String.join(" ", words);

        var rows = DecisionText.optionRows(List.of(new DecisionText.OptionRow(label, support, List.of())), columns);

        assertAll(
                            () -> assertEquals(label, rows.getFirst()),
                            () -> assertTrue(rows.size() > 2, "the support takes more than one row: " + rows),
                            () -> assertTrue(rows.stream().allMatch(row -> TuiLayout.displayWidth(row) <= columns),
                                                "no row passes " + columns + " cells: " + rows),
                            () -> assertEquals(support, rows.stream().skip(1).map(String::strip)
                                                .collect(Collectors.joining(" "))));
    }
}

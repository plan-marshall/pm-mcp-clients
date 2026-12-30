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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Columns of printed rows are as wide as their longest cell, as it is written (CR2-044). */
@DisplayName("columns of printed rows")
@EnableGeneratorController
class PrintedColumnsTest {

    @Test
    @DisplayName("every cell but the last is padded to the longest cell of its column")
    void padsToTheLongestCell() {
        var shortCell = Generators.letterStrings(2, 4).next();
        var longCell = Generators.letterStrings(9, 12).next();
        var last = Generators.letterStrings(3, 6).next();
        var out = new PrintWriter(new StringWriter());

        var padded = PrintedColumns.padded(out, List.of(List.of(shortCell, longCell, last),
                            List.of(longCell, shortCell, last), List.of(shortCell)));

        assertEquals(List.of(
                            List.of(shortCell + " ".repeat(longCell.length() - shortCell.length()), longCell, last),
                            List.of(longCell, shortCell + " ".repeat(longCell.length() - shortCell.length()), last),
                            List.of(shortCell)), padded);
    }

    @Test
    @DisplayName("a cell is measured as it is written: a sign with a wider plain form fills more of its column")
    void measuresTheWrittenText() {
        var word = Generators.letterStrings(3, 6).next();
        var out = AsciiOutput.of(new PrintWriter(new StringWriter()), Map.of("LANG", "C"));

        var padded = PrintedColumns.padded(out, List.of(List.of("\u25ab", word), List.of("x", word)));

        assertEquals(List.of(List.of("\u25ab", word), List.of("x ", word)), padded);
    }
}

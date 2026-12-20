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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The scroll indicators of a long list name their direction and their count; below the width that
 * fits the words they use the direction's arrow and its ASCII fallback.
 */
@EnableGeneratorController
@DisplayName("Scroll indicators")
class ScrollIndicatorTest {

    private static List<String> body(TuiLayout layout, TuiScreen screen, int columns, int rows) {
        var lines = layout.render(screen, columns, rows);
        return lines.subList(2, lines.size() - 2).stream().map(Object::toString).toList();
    }

    private static TuiScreen longList(int selected, int rows) {
        var list = new ArrayList<TuiRow>();
        for (int index = 0; index < rows; index++) {
            list.add(TuiRow.leaf("row-" + index, Generators.letterStrings(4, 8).next() + " " + index));
        }
        return new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, list, selected, "", false, true, 0);
    }

    @Test
    @DisplayName("a list scrolled to the middle names the direction and the count at both edges")
    void indicatorsNameDirectionAndCount() {
        var body = body(new TuiLayout("en"), longList(20, 40), 120, 12);
        var top = body.getFirst().strip();
        var bottom = body.getLast().strip();

        assertAll(
                            () -> assertNotEquals(top, bottom),
                            () -> assertTrue(top.contains("more above"), top),
                            () -> assertTrue(bottom.contains("more below"), bottom),
                            () -> assertTrue(top.matches(".*\\d+ more above.*"), top),
                            () -> assertTrue(bottom.matches(".*\\d+ more below.*"), bottom));
    }

    @Test
    @DisplayName("below the width that fits the words the edges use the arrow glyph and its ASCII fallback")
    void narrowIndicatorsUseArrows() {
        var unicode = body(new TuiLayout("en"), longList(20, 40), 12, 12);
        var ascii = body(new TuiLayout("en", true), longList(20, 40), 12, 12);

        assertAll(
                            () -> assertTrue(unicode.getFirst().strip().startsWith("\u2191"), unicode.getFirst()),
                            () -> assertTrue(unicode.getLast().strip().startsWith("\u2193"), unicode.getLast()),
                            () -> assertTrue(unicode.getFirst().contains(" more"), unicode.getFirst()),
                            () -> assertTrue(unicode.getLast().contains(" more"), unicode.getLast()),
                            () -> assertTrue(ascii.getFirst().strip().startsWith("^"), ascii.getFirst()),
                            () -> assertTrue(ascii.getLast().strip().startsWith("v"), ascii.getLast()),
                            () -> assertTrue(ascii.stream().allMatch(line -> line.codePoints().allMatch(
                                                codePoint -> codePoint <= 0x7F)), String.join("\n", ascii)));
    }
}

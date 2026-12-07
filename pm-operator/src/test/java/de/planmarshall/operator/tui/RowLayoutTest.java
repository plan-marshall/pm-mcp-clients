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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.jspecify.annotations.Nullable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The composition rules of {@link RowLayout}: the grid's columns, the facts giving way first, the
 * title keeping its text, the id never cut, and the roles each cell carries.
 */
@DisplayName("RowLayout")
class RowLayoutTest {

    private static String text(List<TuiSegment> segments) {
        var text = new StringBuilder();
        for (var segment : segments) {
            text.append(segment.text());
        }
        return text.toString();
    }

    private static Style.@Nullable Role roleOf(List<TuiSegment> segments, String part) {
        for (var segment : segments) {
            if (segment.text().contains(part)) {
                return segment.role();
            }
        }
        return null;
    }

    private static RowLayout row(String need, String title, String facts) {
        return RowLayout.builder()
                            .need(need)
                            .state("✓ done", Style.Role.DONE)
                            .title(title)
                            .facts(facts)
                            .build();
    }

    @Test
    @DisplayName("the grid pads the fixed cells and keeps the title and the facts")
    void gridPadsTheCells() {
        var drawn = text(row("! decision", "Fix Relay Transport", "2 of 3 tasks · 25 min").compose(120, true));
        assertAll(
                            () -> assertTrue(drawn.startsWith("! decision"), drawn),
                            () -> assertTrue(drawn.contains("✓ done"), drawn),
                            () -> assertTrue(drawn.contains("Fix Relay Transport"), drawn),
                            () -> assertTrue(drawn.contains("2 of 3 tasks · 25 min"), drawn),
                            () -> assertTrue(drawn.indexOf("Fix Relay Transport") >= 25, drawn));
    }

    @Test
    @DisplayName("the facts give way first, the title keeps its text")
    void factsGiveWayFirst() {
        var title = "Fix Relay Transport";
        var facts = "2 of 3 tasks · 25 min · a long fact that does not fit";
        var drawn = text(RowLayout.builder().title(title).facts(facts).build().compose(60, true));
        assertAll(
                            () -> assertTrue(drawn.contains(title), drawn),
                            () -> assertTrue(drawn.contains("\u2026"), "the facts are cut: " + drawn),
                            () -> assertFalse(drawn.contains(facts), drawn));
    }

    @Test
    @DisplayName("the title is cut only when nothing else gives way")
    void titleCutLast() {
        var drawn = text(RowLayout.builder().title("Fix Relay Transport And A Long Tail").facts("facts")
                            .build().compose(30, true));
        assertAll(
                            () -> assertTrue(drawn.startsWith("Fix Relay Transport"), drawn),
                            () -> assertTrue(drawn.contains("\u2026"), drawn));
    }

    @Test
    @DisplayName("an empty need cell keeps its column")
    void emptyNeedKeepsItsColumn() {
        var withNeed = text(row("! decision", "Fix Relay Transport", "").compose(120, true));
        var withoutNeed = text(row("", "Fix Relay Transport", "").compose(120, true));
        assertEquals(withNeed.indexOf("Fix Relay Transport"), withoutNeed.indexOf("Fix Relay Transport"),
                            withNeed + " / " + withoutNeed);
    }

    @Test
    @DisplayName("the id is never cut for the title's sake")
    void idIsNeverCut() {
        var layout = RowLayout.builder()
                            .need("")
                            .state("✓ done", Style.Role.DONE)
                            .id("fix-relay")
                            .title("A title long enough to be cut away by a narrow line")
                            .facts("25 min")
                            .build();
        var drawn = text(layout.compose(50, true));
        assertTrue(drawn.contains("fix-relay"), drawn);
    }

    @Test
    @DisplayName("below the grid the cells are joined, not padded")
    void belowTheGridNoPadding() {
        var drawn = text(row("! decision", "Fix Relay Transport", "25 min").compose(120, false));
        assertFalse(drawn.contains("  "), "no grid padding: " + drawn);
        assertTrue(drawn.startsWith("! decision ✓ done Fix Relay Transport 25 min"), drawn);
    }

    @Test
    @DisplayName("every cell carries its role")
    void rolesPerCell() {
        var layout = RowLayout.builder()
                            .need("! decision")
                            .state("✓ done", Style.Role.DONE)
                            .id("fix-relay")
                            .title("Fix Relay Transport")
                            .facts("25 min")
                            .build();
        var drawn = layout.compose(120, true);
        assertAll(
                            () -> assertEquals(Style.Role.ATTENTION, roleOf(drawn, "! decision")),
                            () -> assertEquals(Style.Role.DONE, roleOf(drawn, "✓ done")),
                            () -> assertEquals(Style.Role.PLACE, roleOf(drawn, "fix-relay")),
                            () -> assertEquals(Style.Role.MUTED, roleOf(drawn, "25 min")));
    }
}

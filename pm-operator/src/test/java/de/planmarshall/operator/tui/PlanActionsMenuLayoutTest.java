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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * PLAN-22 D5 (TE-120): the plan view's actions menu opens below the header, not at the selected
 * tree row, so the selected row and the selected menu entry never touch as one inverse block.
 */
@DisplayName("PlanActionsMenuLayoutTest")
class PlanActionsMenuLayoutTest {

    @Test
    @DisplayName("the plan view's actions menu stays visible when the selected row is deep in the tree")
    void planActionsMenuStaysVisibleWithDeepSelection() {
        var rows = new ArrayList<TuiRow>();
        for (int index = 0; index < 40; index++) {
            rows.add(TuiRow.leaf("r" + index, "row " + index));
        }
        var menu = TuiMenu.opening("r30",
                            List.of(TuiMenuEntry.enabled("p", "pause", "Pause\u2026")));
        var screen = new TuiScreen("plan-marshall  pm-mcp-clients \u203a Plan One", TuiLevel.Kind.PLAN, rows, 30,
                            "", false, true, 0, null, menu, null);
        var rendered = new TuiLayout("en").render(screen, 80, 24);
        assertTrue(rendered.stream().anyMatch(line -> line.toString().contains("Pause\u2026")),
                            rendered.stream().map(Object::toString).toList().toString());
    }

    @Test
    @DisplayName("the plan view's actions menu opens below the header without adjacent inverse rows")
    void planActionsMenuOpensBelowHeaderWithoutJoinedInverseBlock() {
        var rows = List.of(
                            TuiRow.leaf("r1", "first row"),
                            TuiRow.leaf("r2", "second row"),
                            TuiRow.leaf("r3", "third row"));
        var menu = TuiMenu.opening("r2",
                            List.of(TuiMenuEntry.enabled("p", "pause", "Pause…"),
                                                TuiMenuEntry.enabled("x", "cancel", "End the plan…")));
        var screen = new TuiScreen("plan-marshall  pm-mcp-clients › Plan One", TuiLevel.Kind.PLAN, rows, 1, "", false,
                            true, 0, null, menu, null);
        var rendered = new TuiLayout("en").render(screen, 80, 24);
        var lines = rendered.stream().map(Object::toString).toList();
        var menuIndex = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).contains("Pause…")) {
                menuIndex = i;
                break;
            }
        }
        var invertedRows = new ArrayList<Integer>();
        for (int i = 0; i < rendered.size(); i++) {
            if (!AnsiScreen.parse(rendered.get(i).toAnsi(), 79, 1).invertedRows().isEmpty()) {
                invertedRows.add(i);
            }
        }
        var finalMenuIndex = menuIndex;
        assertAll(
                            () -> assertEquals(2, finalMenuIndex,
                                                "the menu does not open below the header:\n" + lines),
                            () -> {
                                for (int i = 1; i < invertedRows.size(); i++) {
                                    assertNotEquals(invertedRows.get(i - 1) + 1, invertedRows.get(i),
                                                        "two inverse rows touch: " + invertedRows + "\n" + lines);
                                }
                            },
                            () -> assertTrue(invertedRows.size() >= 2,
                                                "expected the menu entry and the selected row inverted: "
                                                                    + invertedRows + "\n" + lines)
        );
    }
}

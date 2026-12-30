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
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.TuiLayout;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The printed needs rows size every column from the widest cell of the rows printed and cut
 * nothing: a row wider than the terminal is broken by the one writer of printed lines.
 */
@EnableGeneratorController
@DisplayName("Printed needs columns: as wide as their longest cell, nothing cut")
class PrintedWideColumnsTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);

    private static int commandStart(String row, String command) {
        return TuiLayout.displayWidth(row.substring(0, row.lastIndexOf(command)));
    }

    @Test
    @DisplayName("every row starts its command at the same offset and keeps a long title whole")
    void needsRowsAlignAndCutNothing() {
        var project = new WorkLocation("prj-" + Generators.letterStrings(3, 5).next(),
                            Generators.letterStrings(4, 10).next(), null);
        var longTitle = Generators.letterStrings(70, 90).next();
        var planId = "plan-" + Generators.letterStrings(3, 5).next();
        var decisionId = "Q-" + Generators.letterStrings(3, 3).next();
        var since = Instant.parse("2026-10-20T11:00:00Z");
        var items = List.of(
                            new NeedsOperatorItem(NeedsOperatorKind.CONDITION, "/api/v1/plans/" + planId, project,
                                                null, new WorkLocation(planId, longTitle, null), since, "plan"),
                            new NeedsOperatorItem(NeedsOperatorKind.CONDITION, null, project, null, null,
                                                since.minusSeconds(60), "plan"),
                            new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/fix-relay/decisions/" + decisionId,
                                                project, null, null, since.minusSeconds(120), "plan"));

        var rows = OverviewFormatting.printedNeedsRows(items, 1, "de", CLOCK, 200, false);
        var starts = new ArrayList<Integer>();
        for (int index = 0; index < items.size(); index++) {
            var command = OverviewFormatting.formatNeedsItemCommand(items.get(index));
            if (!command.isEmpty()) {
                starts.add(commandStart(rows.get(index), command));
            }
        }

        assertAll(
                            () -> assertTrue(rows.getFirst().contains(longTitle), rows.getFirst()),
                            () -> assertTrue(rows.stream().noneMatch(row -> row.contains("\u2026")), rows.toString()),
                            () -> assertTrue(rows.get(2).contains(decisionId), rows.get(2)),
                            () -> assertEquals(1, starts.stream().distinct().count(),
                                                "the commands start in one column: " + String.join("\n", rows)));
    }

    @Test
    @DisplayName("the number column measures three digits for rows numbered past 99")
    void needsRowsMeasureTheNumberColumn() {
        var project = new WorkLocation("prj-" + Generators.letterStrings(3, 5).next(),
                            Generators.letterStrings(4, 10).next(), null);
        var decisionId = "Q-" + Generators.letterStrings(3, 3).next();
        var since = Instant.parse("2026-10-20T11:00:00Z");
        var item = new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/fix-relay/decisions/" + decisionId, project, null,
                            null, since, "plan");
        var items = new ArrayList<NeedsOperatorItem>();
        for (int index = 0; index < 100; index++) {
            items.add(item);
        }

        var rows = OverviewFormatting.printedNeedsRows(items, 1, "de", CLOCK, 200, false);
        var command = OverviewFormatting.formatNeedsItemCommand(item);
        int firstCommandStart = commandStart(rows.getFirst(), command);

        assertAll(
                            () -> assertEquals(100, rows.size()),
                            () -> assertTrue(rows.getFirst().startsWith("  1 "), rows.getFirst()),
                            () -> assertTrue(rows.getLast().startsWith("100 "), rows.getLast()),
                            () -> assertTrue(rows.stream().allMatch(row -> row.endsWith(command)
                                                                    && commandStart(row, command) == firstCommandStart),
                                                String.join("\n", rows)));
    }

    @Test
    @DisplayName("a command longer than a row stays whole behind its act")
    void longCommandStaysWhole() {
        var project = new WorkLocation("prj-" + Generators.letterStrings(3, 5).next(),
                            Generators.letterStrings(4, 10).next(), null);
        var since = Instant.parse("2026-10-20T11:00:00Z");
        var planId = Generators.letterStrings(70, 70).next();
        var item = new NeedsOperatorItem(NeedsOperatorKind.CONDITION,
                            "/api/v1/plans/" + planId, project, null, new WorkLocation(planId, planId, null), since,
                            "plan");

        var rows = OverviewFormatting.printedNeedsRows(List.of(item), 1, "en", CLOCK, 200, false);
        var command = OverviewFormatting.formatNeedsItemCommand(item);

        assertAll(
                            () -> assertEquals(1, rows.size()),
                            () -> assertTrue(TuiLayout.displayWidth(command) > 70, command),
                            () -> assertTrue(rows.getFirst().endsWith(command), rows.getFirst()));
    }
}

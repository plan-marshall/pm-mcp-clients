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
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.TuiLayout;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * At 120 columns the printed needs rows still size their columns from the widest label of the
 * rows printed, so every later column keeps one cell offset.
 */
@EnableGeneratorController
@DisplayName("Printed needs columns at 120 columns")
class PrintedWideColumnsTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);

    @Test
    @DisplayName("every later column starts at the same offset at 120 columns")
    void needsRowsAlignAt120Columns() {
        var project = new WorkLocation("prj-" + Generators.letterStrings(3, 5).next(),
                            Generators.letterStrings(4, 10).next(), null);
        var decisionId = "Q-" + Generators.letterStrings(3, 3).next();
        var since = Instant.parse("2026-10-20T11:00:00Z");
        var items = List.of(
                            new NeedsOperatorItem(NeedsOperatorKind.LANDING_FAILED,
                                                "/api/v1/plans/" + Generators.letterStrings(3, 5).next(), project,
                                                null, null, since, "plan"),
                            new NeedsOperatorItem(NeedsOperatorKind.CONDITION, null, project, null, null,
                                                since.minusSeconds(60), "plan"),
                            new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/fix-relay/decisions/" + decisionId,
                                                project, null, null, since.minusSeconds(120), "plan"));
        var rows = OverviewFormatting.printedNeedsRows(items, 1, "de", CLOCK, 120, false);

        int actWidth = items.stream()
                            .mapToInt(item -> TuiLayout.displayWidth(
                                                MessageCatalogue.format("de",
                                                                    "operator.overview.act." + item.kind().value(),
                                                                    Map.of())))
                            .max().orElseThrow();
        int maxCommand = items.stream()
                            .mapToInt(item -> TuiLayout.displayWidth(OverviewFormatting.formatNeedsItemCommand(item)))
                            .max().orElseThrow();
        int subjectWidth = 120 - (28 + actWidth + maxCommand);
        int actStart = 3;
        int idStart = actStart + actWidth + 1;
        int scopeStart = idStart + 6 + 1;
        int subjectStart = scopeStart + 8 + 1;
        int ageStart = subjectStart + subjectWidth + 1;

        assertAll(
                            () -> assertTrue(subjectWidth > 0));
        for (int index = 0; index < items.size(); index++) {
            final int rowIndex = index;
            var item = items.get(index);
            var line = rows.get(index);
            var act = MessageCatalogue.format("de", "operator.overview.act." + item.kind().value(), Map.of());
            var scope = MessageCatalogue.format("de", "common.kind.project", Map.of());
            var command = OverviewFormatting.formatNeedsItemCommand(item);
            assertAll(
                                () -> assertTrue(TuiLayout.displayWidth(line) <= 120, line),
                                () -> assertEquals(String.valueOf(rowIndex + 1), line.substring(0, actStart).strip()),
                                () -> assertEquals(act, line.substring(actStart, actStart + actWidth).strip()),
                                () -> assertEquals(item.kind() == NeedsOperatorKind.DECISION ? decisionId : "",
                                                    line.substring(idStart, idStart + 6).strip()),
                                () -> assertEquals(scope, line.substring(scopeStart, scopeStart + 8).strip()),
                                () -> assertFalse(line.substring(subjectStart, ageStart).isBlank(), line),
                                () -> assertEquals(120 - maxCommand,
                                                    TuiLayout.displayWidth(line.substring(0, line.indexOf(command))),
                                                    "the rendered line places the command at the 120-column budget: " + line),
                                () -> assertTrue(line.endsWith(command), line));
        }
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
        var rows = OverviewFormatting.printedNeedsRows(items, 1, "de", CLOCK, 80, false);
        var command = OverviewFormatting.formatNeedsItemCommand(item);
        int firstCommandStart = TuiLayout.displayWidth(rows.getFirst().substring(0,
                            rows.getFirst().lastIndexOf(command)));

        assertAll(
                            () -> assertEquals(100, rows.size()),
                            () -> assertTrue(rows.getFirst().startsWith("  1 "), rows.getFirst()),
                            () -> assertTrue(rows.getLast().startsWith("100 "), rows.getLast()),
                            () -> assertTrue(rows.stream().allMatch(row -> TuiLayout.displayWidth(row) <= 80),
                                                String.join("\n", rows)));
        for (int index = 0; index < rows.size(); index++) {
            final int rowIndex = index;
            var row = rows.get(rowIndex);
            assertAll(
                                () -> assertTrue(row.endsWith(command), row),
                                () -> assertEquals(firstCommandStart,
                                                    TuiLayout.displayWidth(row.substring(0,
                                                                        row.lastIndexOf(command))),
                                                    row));
        }
    }

    @Test
    @DisplayName("a long command omits the empty subject cell and keeps the row within 80 columns")
    void longCommandOmitsTheEmptySubjectCell() {
        var project = new WorkLocation("prj-" + Generators.letterStrings(3, 5).next(),
                            Generators.letterStrings(4, 10).next(), null);
        var since = Instant.parse("2026-10-20T11:00:00Z");
        var planId = Generators.letterStrings(70, 70).next();
        var item = new NeedsOperatorItem(NeedsOperatorKind.CONDITION,
                            "/api/v1/plans/" + planId, project, null, new WorkLocation(planId, planId, null), since,
                            "plan");
        var rows = OverviewFormatting.printedNeedsRows(List.of(item), 1, "en", CLOCK, 80, false);
        var command = OverviewFormatting.formatNeedsItemCommand(item);

        assertAll(
                            () -> assertEquals(1, rows.size()),
                            () -> assertTrue(TuiLayout.displayWidth(command) > 70, command),
                            () -> assertTrue(TuiLayout.displayWidth(rows.getFirst()) <= 80, rows.getFirst()),
                            () -> assertTrue(rows.getFirst().endsWith(command), rows.getFirst()));
    }

    @Test
    @DisplayName("an over-budget prefix omits the act cell for three-digit numbers and keeps the command")
    void overBudgetPrefixOmitsTheActCell() {
        var project = new WorkLocation("prj-" + Generators.letterStrings(3, 5).next(),
                            Generators.letterStrings(4, 10).next(), null);
        var since = Instant.parse("2026-10-20T11:00:00Z");
        var planId = Generators.letterStrings(70, 70).next();
        var item = new NeedsOperatorItem(NeedsOperatorKind.CONDITION,
                            "/api/v1/plans/" + planId, project, null, new WorkLocation(planId, planId, null), since,
                            "plan");
        var items = new ArrayList<NeedsOperatorItem>();
        for (int index = 0; index < 100; index++) {
            items.add(item);
        }
        var rows = OverviewFormatting.printedNeedsRows(items, 1, "en", CLOCK, 80, false);
        var command = OverviewFormatting.formatNeedsItemCommand(item);

        assertAll(
                            () -> assertEquals(100, rows.size()),
                            () -> assertTrue(rows.getLast().startsWith("100 "), rows.getLast()),
                            () -> assertTrue(rows.getLast().endsWith(command), rows.getLast()),
                            () -> assertTrue(rows.stream().allMatch(row -> TuiLayout.displayWidth(row) <= 80),
                                                String.join("\n", rows)));
    }
}

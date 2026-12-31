/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.system;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.system.WorkerMetric;
import de.planmarshall.api.system.WorkerState;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiSegment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The worker row of the system view draws in the order the design shows
 * ({@code doc/design/terminal-client/25-system.adoc#print}): role, harness, model, state, plan.
 */
@DisplayName("The system view's worker row")
@EnableGeneratorController
class SystemWorkerRowTest {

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

    @Test
    @DisplayName("the figure of the full screen keeps a blank behind a long model, and every plan in one column")
    void figureMeasuresItsColumns() {
        var longModel = Generators.letterStrings(14, 20).next().toLowerCase(Locale.ROOT);
        var firstPlan = Generators.letterStrings(8, 8).next().toLowerCase(Locale.ROOT);
        var secondPlan = Generators.letterStrings(9, 9).next().toLowerCase(Locale.ROOT);
        var workers = List.of(new WorkerMetric("implement", "claude", longModel, WorkerState.BUSY, firstPlan),
                            new WorkerMetric("review", "codex", "fable", WorkerState.BUSY, secondPlan));

        var rows = SystemView.workers(workers, "en").details();

        assertAll(
                            () -> assertTrue(rows.getFirst().contains(longModel + " busy"), rows.toString()),
                            () -> assertEquals(rows.getFirst().indexOf(firstPlan), rows.get(1).indexOf(secondPlan),
                                                rows.toString()));
    }

    @ParameterizedTest(name = "at {0} columns")
    @ValueSource(ints = {100, 160})
    @DisplayName("draws role, harness, model, state and plan in the design's order")
    void drawsTheDesignsOrder(int columns) {
        var role = Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var harness = Generators.letterStrings(3, 7).next().toLowerCase(Locale.ROOT);
        var model = Generators.letterStrings(3, 8).next().toLowerCase(Locale.ROOT);
        var plan = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
        var worker = new WorkerMetric(role, harness, model, WorkerState.BUSY, plan);

        var segments = SystemView.workerLayout("en", worker).compose(columns, true);
        var tokens = text(segments).trim().split("\\s+");

        assertAll(
                            () -> assertEquals(5, tokens.length, String.join("|", tokens)),
                            () -> assertEquals(role, tokens[0]),
                            () -> assertEquals(harness, tokens[1]),
                            () -> assertEquals(model, tokens[2]),
                            () -> assertEquals("busy", tokens[3]),
                            () -> assertEquals(plan, tokens[4]),
                            () -> assertEquals(Style.Role.RUNNING, roleOf(segments, "busy")));
    }
}

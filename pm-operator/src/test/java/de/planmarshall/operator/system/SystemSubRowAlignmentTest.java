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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiScreen;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("the system view's sub-rows align at 80 and 120 columns in en and de")
class SystemSubRowAlignmentTest {

    private static final String SUB_ROW_INDENT = "          ";

    private static List<String> render(SystemLevel level, String locale, int columns) {
        var layout = new TuiLayout(locale);
        var screen = new TuiScreen(level.breadcrumb(locale), TuiLevel.Kind.SYSTEM, level.rows(locale), 0,
                            "", false, true, 0);
        return layout.render(screen, columns, 60).stream().map(Object::toString).toList();
    }

    @ParameterizedTest(name = "{0} at {1} columns")
    @CsvSource({"en,80", "en,120", "de,80", "de,120"})
    @DisplayName("every figure detail and every section row starts in the sub-row column")
    void subRowsAlign(String locale, int columns) {
        var level = SystemLevel.root(SystemLevelTest.sampleSnapshot(), SystemLevelTest.sampleSnapshot().window(),
                            "model", null);
        var rootLines = render(level, locale, columns);
        var rootRows = level.rows(locale);
        for (var row : rootRows) {
            if (row.details() == null) {
                continue;
            }
            for (var detail : row.details().split("\n")) {
                var trimmed = detail.strip();
                var probe = trimmed.substring(0, Math.min(20, trimmed.length()));
                assertTrue(rootLines.stream().anyMatch(line -> line.startsWith(SUB_ROW_INDENT)
                                                        && line.stripLeading().startsWith(probe)),
                                    locale + " " + columns + ": detail not at the sub-row column: " + trimmed);
            }
        }
        for (var section : Arrays.stream(SystemLevel.Section.values())
                            .filter(candidate -> candidate != SystemLevel.Section.ROOT).toList()) {
            var rows = level.rows(locale, section);
            var layout = new TuiLayout(locale);
            var screen = new TuiScreen(level.breadcrumb(locale, section), TuiLevel.Kind.SYSTEM, rows, -1,
                                "", false, true, 0);
            var lines = layout.render(screen, columns, 60).stream().map(Object::toString).toList();
            if (section == SystemLevel.Section.WORKERS && "de".equals(locale) && columns == 80) {
                assertTrue(lines.stream().anyMatch(line -> line.contains("besch\u00e4ftigt")),
                                    "the German worker state is cut at 80: " + String.join("\n", lines));
            }
            for (var row : rows) {
                var trimmed = row.line().strip();
                var probe = trimmed.substring(0, Math.min(5, trimmed.length()));
                assertAll(
                                    () -> assertTrue(lines.stream().anyMatch(line -> line.startsWith(SUB_ROW_INDENT)
                                                                            && line.stripLeading().startsWith(probe)),
                                                        locale + " " + columns + " " + section + ": sub-row not at "
                                                                            + SUB_ROW_INDENT.length() + ": " + row.line()));
            }
        }
        var figureRow = rootLines.stream().filter(line -> line.contains(level.breadcrumb(locale)) || line.contains("Runtime")
                            || line.contains("Laufzeit")).findFirst();
        assertTrue(figureRow.isPresent(), "no figure row rendered");
    }
}

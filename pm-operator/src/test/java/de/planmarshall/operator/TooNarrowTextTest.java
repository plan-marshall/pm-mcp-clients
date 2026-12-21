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

import java.util.Locale;
import java.util.Map;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.tui.FullScreenAvailability;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiScreenDriver;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@DisplayName("the too-narrow fallback text names the needed and actual width")
class TooNarrowTextTest {

    private static int literalNeeded(TuiLayout.View view) {
        return view == TuiLayout.View.REPORTS ? 70 : 60;
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(TuiLayout.View.class)
    @DisplayName("every full-screen view names both widths at one cell below needed(view), in en and de")
    void everyViewNamesBothWidths(TuiLayout.View view) {
        int needed = literalNeeded(view);
        int actual = needed - 1;
        var verdict = FullScreenAvailability.refused(FullScreenAvailability.Reason.TOO_NARROW);
        var key = switch (view) {
            case SYSTEM -> "operator.system.too_narrow";
            case OVERVIEW -> "operator.overview.too_narrow";
            default -> "operator.tui.unavailable.too_narrow";
        };
        for (var locale : MessageCatalogue.SUPPORTED_LOCALES) {
            var line = TuiScreenDriver.unavailableLine(locale, view, verdict, actual);
            var expected = MessageCatalogue.format(locale, key, Map.of("needed", needed, "actual", actual));
            assertAll(locale + " " + view,
                                () -> assertEquals(needed, TuiLayout.needed(view),
                                                    "the view's own width is a literal, not one constant"),
                                () -> assertEquals(expected, line, "the needed and actual widths in their places"),
                                () -> assertFalse(line.contains("{needed}"), line),
                                () -> assertFalse(line.contains("{actual}"), line),
                                () -> assertFalse(line.contains("{columns}"), line),
                                () -> assertFalse(line.contains("too_narrow"), line));
        }
    }

    @Test
    @DisplayName("the system view keeps its own too-narrow text and the overview its own")
    void viewSpecificTexts() {
        var narrow = FullScreenAvailability.refused(FullScreenAvailability.Reason.TOO_NARROW);

        assertEquals(MessageCatalogue.format(Locale.ENGLISH.getLanguage(), "operator.system.too_narrow",
                                                Map.of("needed", 60, "actual", 59)),
                            TuiScreenDriver.unavailableLine("en", TuiLayout.View.SYSTEM, narrow, 59));
        assertEquals(MessageCatalogue.format("de", "operator.overview.too_narrow",
                                                Map.of("needed", 60, "actual", 59)),
                            TuiScreenDriver.unavailableLine("de", TuiLayout.View.OVERVIEW, narrow, 59));
    }

    @Test
    @DisplayName("a reason other than too narrow keeps its own line without width numbers")
    void otherReasonsKeepTheirLine() {
        var dumb = FullScreenAvailability.refused(FullScreenAvailability.Reason.DUMB_TERMINAL);
        var line = TuiScreenDriver.unavailableLine("en", TuiLayout.View.OVERVIEW, dumb, 59);

        assertEquals(MessageCatalogue.format("en", "operator.tui.unavailable.dumb_terminal", Map.of()), line);
        assertFalse(line.contains("59"), line);
    }
}

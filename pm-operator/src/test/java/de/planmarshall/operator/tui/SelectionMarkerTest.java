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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.LinkedHashSet;
import java.util.List;

import de.planmarshall.api.process.NodeState;
import de.planmarshall.operator.overview.OverviewFormatting;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The selected-row marker is a character of its own: no state glyph, in the Unicode table or in
 * its ASCII fallback, so a selected running row never reads {@code ▶ ▶ running} or {@code > > running}.
 */
@EnableGeneratorController
@DisplayName("The selection marker")
class SelectionMarkerTest {

    @Test
    @DisplayName("is no state glyph in Unicode or in the ASCII form")
    void selectionMarkerIsNoStateGlyph() {
        var title = Generators.letterStrings(4, 8).next();
        var row = TuiRow.leaf("row", title);
        var screen = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, List.of(row), 0, "", false, true, 0);
        var unicodeMarker = markerOf(new TuiLayout("en"), screen, title);
        var asciiMarker = markerOf(new TuiLayout("en", true), screen, title);

        var stateGlyphs = new LinkedHashSet<String>();
        for (var state : NodeState.values()) {
            stateGlyphs.add(Glyphs.stateGlyph(state));
            stateGlyphs.add(Glyphs.stateGlyph(state, true));
        }
        stateGlyphs.add(Glyphs.PAUSED);
        stateGlyphs.add(Glyphs.ascii(Glyphs.PAUSED));
        for (var phase : OverviewFormatting.stateGlyphPhases()) {
            var glyph = OverviewFormatting.stateGlyph(phase);
            stateGlyphs.add(glyph);
            stateGlyphs.add(Glyphs.ascii(glyph));
        }

        assertAll(
                            () -> assertFalse(stateGlyphs.contains(unicodeMarker),
                                                "the selection marker " + unicodeMarker + " is a state glyph: " + stateGlyphs),
                            () -> assertFalse(stateGlyphs.contains(asciiMarker),
                                                "the ASCII selection marker " + asciiMarker + " is a state glyph: " + stateGlyphs));
    }

    @Test
    @DisplayName("reads differently from the running glyph of a selected running row in both tables")
    void selectedRunningRowReadsTwoDifferentGlyphs() {
        var title = Generators.letterStrings(4, 8).next();
        var running = TuiRow.laidOut("running", RowLayout.builder()
                            .state(Glyphs.RUNNING + " running", Style.Role.RUNNING).title(title).build(), null);
        var screen = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, List.of(running), 0, "", false, true, 0);
        var unicode = rowLine(new TuiLayout("en"), screen, title);
        var ascii = rowLine(new TuiLayout("en", true), screen, title);

        assertAll(
                            () -> assertNotEquals(unicode.codePointAt(0), unicode.codePointAt(2),
                                                "selected running row reads the same glyph twice: " + unicode),
                            // The plain running sign is two cells (>>), so the signs are compared, not their first cell.
                            () -> assertNotEquals(ascii.split(" ")[0], ascii.split(" ")[1],
                                                "ASCII selected running row reads the same glyph twice: " + ascii),
                            () -> assertTrue(ascii.startsWith("> >> running"), ascii));
    }

    private static String markerOf(TuiLayout layout, TuiScreen screen, String title) {
        var line = rowLine(layout, screen, title);
        return line.substring(0, line.indexOf(' '));
    }

    private static String rowLine(TuiLayout layout, TuiScreen screen, String title) {
        return layout.render(screen, 60, 8).stream()
                            .map(Object::toString)
                            .filter(line -> line.contains(title))
                            .findFirst()
                            .orElseThrow();
    }
}

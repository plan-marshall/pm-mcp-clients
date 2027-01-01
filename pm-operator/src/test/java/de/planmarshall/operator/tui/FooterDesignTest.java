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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Footers from the registry (PLAN-22 D2): the literal footer lines of the design
 * ({@code doc/design/terminal-client/15-overview.adoc#full-screen-footer}) at 80, 120 and 200
 * columns in both languages. The expected strings are literals of the design, not the registry's
 * own output, so a footer that deviates from the design fails even when the registry and the
 * footer agree.
 */
@DisplayName("FooterDesignTest")
class FooterDesignTest {

    private static final int REPORTS = 7;
    private static final Set<TuiKeyAction> RUNNING_PLAN = Set.of(TuiKeyAction.COMPLETION);

    private static String footer(TuiLevel.Kind kind, String locale, int columns) {
        return switch (kind) {
            case OVERVIEW -> TuiKeyRegistry.footer(kind, locale, REPORTS, columns - 1);
            case PLAN -> TuiKeyRegistry.footer(kind, locale, 0, columns - 1, RUNNING_PLAN);
            default -> TuiKeyRegistry.footer(kind, locale, 0, columns - 1);
        };
    }

    private static final Map<List<Object>, String> DESIGN = Map.ofEntries(
                        Map.entry(List.of(TuiLevel.Kind.OVERVIEW, "en", 80),
                                            "↑↓ move   Enter open   ? help   q leave   E ended work   R 7 reports   / filter"),
                        Map.entry(List.of(TuiLevel.Kind.OVERVIEW, "en", 120),
                                            "↑↓ move   Enter open   ? help   q leave   E ended work   R 7 reports   / filter"),
                        Map.entry(List.of(TuiLevel.Kind.OVERVIEW, "en", 200),
                                            "↑↓ move   Enter open   ? help   q leave   E ended work   R 7 reports   / filter"),
                        Map.entry(List.of(TuiLevel.Kind.OVERVIEW, "de", 80),
                                            "↑↓ bewege   Enter öffne   q verlasse   E beendete Arbeit   ? mehr"),
                        Map.entry(List.of(TuiLevel.Kind.OVERVIEW, "de", 120),
                                            "↑↓ bewege   Enter öffne   ? Hilfe   q verlasse   E beendete Arbeit   R 7 Berichte   / filtere"),
                        Map.entry(List.of(TuiLevel.Kind.OVERVIEW, "de", 200),
                                            "↑↓ bewege   Enter öffne   ? Hilfe   q verlasse   E beendete Arbeit   R 7 Berichte   / filtere"),
                        Map.entry(List.of(TuiLevel.Kind.PLAN, "en", 80),
                                            "↑↓ move   Enter open   Esc back   a actions   q leave   e epic   ? more"),
                        Map.entry(List.of(TuiLevel.Kind.PLAN, "en", 120),
                                            "↑↓ move   Enter open   Esc back   a actions   q leave   e epic   p project   Space fold   . where it is   ? more"),
                        Map.entry(List.of(TuiLevel.Kind.PLAN, "en", 200),
                                            "↑↓ move   Enter open   Esc back   a actions   ? help   q leave   e epic   p project   Space fold   . where it is   * open all   n not in this plan   t tokens   d changes"),
                        Map.entry(List.of(TuiLevel.Kind.PLAN, "de", 80),
                                            "↑↓ bewege   Enter öffne   Esc zurück   a Aktionen   q verlasse   ? mehr"),
                        Map.entry(List.of(TuiLevel.Kind.PLAN, "de", 120),
                                            "↑↓ bewege   Enter öffne   Esc zurück   a Aktionen   q verlasse   e Epic   p Projekt   Space klappen   ? mehr"),
                        Map.entry(List.of(TuiLevel.Kind.PLAN, "de", 200),
                                            "↑↓ bewege   Enter öffne   Esc zurück   a Aktionen   ? Hilfe   q verlasse   e Epic   p Projekt   Space klappen   . wo er steht   * öffne alle   n nicht in diesem Plan   t Token   d Änderungen"),
                        Map.entry(List.of(TuiLevel.Kind.EPIC, "en", 80),
                                            "↑↓ move   Enter open   Esc back   a actions   q leave   p project   ? more"),
                        Map.entry(List.of(TuiLevel.Kind.EPIC, "en", 120),
                                            "↑↓ move   Enter open   Esc back   a actions   ? help   q leave   p project   ! what needs you"),
                        Map.entry(List.of(TuiLevel.Kind.EPIC, "en", 200),
                                            "↑↓ move   Enter open   Esc back   a actions   ? help   q leave   p project   ! what needs you"),
                        Map.entry(List.of(TuiLevel.Kind.EPIC, "de", 80),
                                            "↑↓ bewege   Enter öffne   Esc zurück   a Aktionen   q verlasse   ? mehr"),
                        Map.entry(List.of(TuiLevel.Kind.EPIC, "de", 120),
                                            "↑↓ bewege   Enter öffne   Esc zurück   a Aktionen   ? Hilfe   q verlasse   p Projekt   ! was dich braucht"),
                        Map.entry(List.of(TuiLevel.Kind.EPIC, "de", 200),
                                            "↑↓ bewege   Enter öffne   Esc zurück   a Aktionen   ? Hilfe   q verlasse   p Projekt   ! was dich braucht")
    );

    @Test
    @DisplayName("the overview, the plan view and the epic view render the design's literal footers")
    void literalFootersMatchTheDesign() {
        for (var entry : DESIGN.entrySet()) {
            var key = entry.getKey();
            var kind = (TuiLevel.Kind) key.get(0);
            var locale = (String) key.get(1);
            var columns = (Integer) key.get(2);
            assertEquals(entry.getValue(), footer(kind, locale, columns),
                                kind + " " + locale + " at " + columns + " columns");
        }
    }

    @Test
    @DisplayName("the overview keeps the reports count and the filter at 80 columns and the German plan view keeps q verlasse")
    void reportsAndLeaveAreKeptAtEightyColumns() {
        var overview = footer(TuiLevel.Kind.OVERVIEW, "en", 80);
        var planDe = footer(TuiLevel.Kind.PLAN, "de", 80);
        assertTrue(overview.contains("R 7 reports") && overview.contains("/ filter"), overview);
        assertTrue(planDe.contains("q verlasse"), planDe);
    }
}

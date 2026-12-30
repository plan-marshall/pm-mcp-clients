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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import de.planmarshall.api.message.MessageCatalogue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * PLAN-22 D4: the help overlay names every key with its act (TE-103), files E, S and R under
 * views (TE-111), shows the selected row in full before its command at 80 columns with no empty
 * rows below the box (TE-112), and draws over the list without a leftover inverse cell (TE-119).
 */
@DisplayName("HelpOverlayTest")
class HelpOverlayTest {

    private static final List<String> LOCALES = List.of("en", "de");

    @Test
    @DisplayName("on every level and in both languages every key is named with its act")
    void helpNamesEachKeyWithItsActOnEveryLevel() {
        var failures = new ArrayList<String>();
        for (var kind : TuiLevel.Kind.values()) {
            for (var locale : LOCALES) {
                var cells = cells(TuiKeyRegistry.helpGroups(kind, locale));
                for (var binding : TuiKeyRegistry.bindings(kind)) {
                    if (kind == TuiLevel.Kind.OVERVIEW && binding.action() == TuiKeyAction.BACK) {
                        // The plans root has no level below it: back is not listed there (D1).
                        continue;
                    }
                    var display = TuiKeyRegistry.displayOf(binding.trigger());
                    var label = TuiKeyRegistry.label(binding.action(), kind, locale, 0);
                    var found = cells.stream().anyMatch(cell -> hasToken(cell, display)
                                        && cell.endsWith(" " + label));
                    if (!found) {
                        failures.add(kind + " " + locale + ": " + binding.action() + " key " + display
                                            + " not named with act '" + label + "' in " + cells);
                    }
                }
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    @DisplayName("CR2-347: with LANG=C the overlay names the arrow keys by words, never ^ and v between k and j")
    void plainOverlayNamesTheArrowKeysByWords() {
        var screen = new TuiScreen("plan-marshall", TuiLevel.Kind.OVERVIEW, List.of(), -1, "", true, true, 0);

        var plain = new TuiLayout("en", true).render(screen, 100, 24).stream().map(Object::toString)
                            .collect(Collectors.joining("\n"));
        var utf8 = new TuiLayout("en", false).render(screen, 100, 24).stream().map(Object::toString)
                            .collect(Collectors.joining("\n"));

        assertAll(
                            () -> assertTrue(plain.contains("Up k Down j move"), plain),
                            () -> assertFalse(plain.contains("^ k"), plain),
                            () -> assertFalse(plain.contains("v j"), plain),
                            () -> assertTrue(plain.chars().allMatch(character -> character < 0x80), plain),
                            () -> assertTrue(utf8.contains("\u2191 k \u2193 j move"), utf8));
    }

    @Test
    @DisplayName("CR2-334: with LANG=C the German overlay measures the names of its groups as they are written")
    void plainGermanOverlayKeepsItsColumn() {
        var groups = TuiKeyRegistry.helpGroups(TuiLevel.Kind.OVERVIEW, "de", true);
        var starts = groups.stream().map(HelpOverlayTest::cellsStart).distinct().toList();

        assertAll(
                            () -> assertTrue(groups.stream().allMatch(line -> line.chars().allMatch(c -> c < 0x80)),
                                                groups.toString()),
                            () -> assertEquals(1, starts.size(), "every group's keys start in one column: " + groups));
    }

    /** The column the keys of a group line start in: behind its name and the blanks after it. */
    private static int cellsStart(String line) {
        int gap = line.indexOf("  ");
        int index = gap;
        while (index < line.length() && line.charAt(index) == ' ') {
            index++;
        }
        return index;
    }

    @Test
    @DisplayName("E, S and R are filed under views, not under actions")
    void viewsGroupNamesEndedSystemAndReports() {
        for (var locale : LOCALES) {
            var groups = TuiKeyRegistry.helpGroups(TuiLevel.Kind.OVERVIEW, locale);
            var viewsLabel = MessageCatalogueHelper.views(locale);
            var actionsLabel = MessageCatalogueHelper.actions(locale);
            var views = line(groups, viewsLabel);
            var actions = line(groups, actionsLabel);
            assertAll(locale,
                                () -> assertTrue(views.contains(TuiKeyRegistry.displayOf("E"))
                                                    && views.contains(TuiKeyRegistry.label(TuiKeyAction.ENDED,
                                                    TuiLevel.Kind.OVERVIEW, locale, 0)),
                                                    views),
                                () -> assertTrue(views.contains(TuiKeyRegistry.displayOf("S"))
                                                    && views.contains(TuiKeyRegistry.label(TuiKeyAction.SYSTEM,
                                                    TuiLevel.Kind.OVERVIEW, locale, 0)),
                                                    views),
                                () -> assertTrue(views.contains(TuiKeyRegistry.displayOf("R"))
                                                    && views.contains(TuiKeyRegistry.label(TuiKeyAction.REPORTS,
                                                    TuiLevel.Kind.OVERVIEW, locale, 0)),
                                                    views),
                                () -> assertFalse(actions.contains("ended work"), actions),
                                () -> assertFalse(actions.contains("beendete Arbeit"), actions));
        }
    }

    @Test
    @DisplayName("the system help names the grouping and scope switches in every state")
    void systemHelpNamesDefaultGroupingTarget() {
        var en = String.join("\n", TuiKeyRegistry.helpGroups(TuiLevel.Kind.SYSTEM, "en"));
        var de = String.join("\n", TuiKeyRegistry.helpGroups(TuiLevel.Kind.SYSTEM, "de"));
        assertTrue(en.contains("b group by") && en.contains("p switch project"), en);
        assertTrue(de.contains("b gruppiere") && de.contains("p wechsle Projekt"), de);
    }

    @Test
    @DisplayName("at 80 columns the overlay shows the selected row in full before its command and fills the body to the box bottom")
    void selectedRowInFullAndNoEmptyRowsBelowTheBox() {
        var rowText = "! decision   ! waiting   plan   Drop the legacy endpoints   finalize · answer Q-014";
        var row = TuiRow.leaf("need-1", rowText);
        var screen = new TuiScreen("What needs you · what runs", TuiLevel.Kind.OVERVIEW, List.of(row), 0, "", true,
                            true, 0);
        var rendered = new TuiLayout("en").render(screen, 80, 24);
        var lines = rendered.stream().map(Object::toString).toList();
        var body = lines.subList(2, lines.size() - 2);
        var interior = new StringBuilder();
        for (var line : body) {
            if (line.startsWith("│") || line.startsWith("┌")) {
                interior.append(line.substring(1, line.length() - 1)).append('\n');
            }
        }
        assertAll(
                            () -> assertTrue(compact(interior.toString()).contains(compact(rowText)),
                                                "selected row is not in full:\n" + String.join("\n", body)),
                            () -> assertTrue(compact(interior.toString()).contains(compact("answer Q-014")),
                                                "the command is not shown:\n" + String.join("\n", body)),
                            () -> assertTrue(body.getLast().startsWith("└"),
                                                "no box bottom on the body's last line:\n"
                                                                    + String.join("\n", body)),
                            () -> assertFalse(body.get(body.size() - 2).isBlank(),
                                                "no empty row below the box:\n" + String.join("\n", body))
        );
    }

    @Test
    @DisplayName("the overlay draws over the list without an inverse cell standing")
    void overlayDrawsPlainOverSelection() {
        var rows = List.of(
                            new TuiRow("r1", List.of(TuiSegment.plain("first row title")), "details one", false, true),
                            new TuiRow("r2", List.of(TuiSegment.plain("second row title")), "details two", false, true));
        var help = new TuiScreen("What needs you", TuiLevel.Kind.OVERVIEW, rows, 0, "", true, true, 0);
        var rendered = new TuiLayout("en").render(help, 80, 24);

        assertAll(
                            () -> assertTrue(rendered.stream().noneMatch(line -> line.toAnsi().contains("[7m")),
                                                rendered.stream().map(Object::toString).toList().toString()),
                            () -> assertTrue(rendered.stream().skip(2).limit(20)
                                                                    .allMatch(line -> {
                                                                        var text = line.toString();
                                                                        return text.startsWith("┌") || text.startsWith("│")
                                                                                            || text.startsWith("└");
                                                                    }),
                                                rendered.stream().map(Object::toString).toList().toString())
        );
    }

    private static String line(List<String> groups, String label) {
        return groups.stream().filter(group -> group.startsWith(label)).findFirst()
                            .orElseThrow(() -> new AssertionError("no group " + label + " in " + groups));
    }

    private static List<String> cells(List<String> groups) {
        var cells = new ArrayList<String>();
        for (var group : groups) {
            var parts = group.split(" {2,}");
            cells.addAll(Arrays.asList(parts).subList(1, parts.length));
        }
        return cells;
    }

    private static boolean hasToken(String cell, String token) {
        return Pattern.compile("(?<!\\S)" + Pattern.quote(token) + "(?!\\S)").matcher(cell).find();
    }

    private static String compact(String text) {
        return text.replaceAll("\\s+", "");
    }

    private static final class MessageCatalogueHelper {
        private MessageCatalogueHelper() {
        }

        static String views(String locale) {
            return MessageCatalogue.format(locale,
                                "operator.overview.help.views", Map.of());
        }

        static String actions(String locale) {
            return MessageCatalogue.format(locale,
                                "operator.overview.keys.actions", Map.of());
        }
    }
}

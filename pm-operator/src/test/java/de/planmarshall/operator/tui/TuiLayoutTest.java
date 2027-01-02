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

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jline.utils.AttributedString;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.overview.ProjectsOverviewLevel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("TuiLayout")
@EnableGeneratorController
class TuiLayoutTest {

    private final TuiLayout layout = new TuiLayout("en");

    private static TuiScreen screen(int selected, int rows) {
        var list = new ArrayList<TuiRow>();
        for (int index = 0; index < rows; index++) {
            list.add(new TuiRow("row-" + index, List.of(TuiSegment.plain("row number " + index + " title")),
                                "details of row " + index, index == 0, true));
        }
        return new TuiScreen("Running work \u00b7 projects", TuiLevel.Kind.OVERVIEW, list, selected, "",
                            false, true, 3);
    }

    private static TuiScreen oneRow(TuiRow row, int selected) {
        return new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, List.of(row), selected, "", false, true, 0);
    }

    private static AttributedString onlyRow(TuiLayout layout, TuiRow row, int selected, int columns) {
        return layout.render(oneRow(row, selected), columns, 8).stream()
                            .filter(line -> line.toString().startsWith("\u203a")
                                                || line.toString().startsWith("  "))
                            .findFirst()
                            .orElseThrow();
    }

    private static List<String> plainLines(List<AttributedString> lines) {
        return lines.stream().map(AttributedString::toString).toList();
    }

    @Test
    @DisplayName("a filter being typed shows a cursor and the apply and clear keys, an applied one does not (CR2-059)")
    void filterEditingLooksDifferent() {
        var row = TuiRow.leaf("a", "alpha");
        var editing = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, List.of(row), 0, "fix", false, true,
                            0, null, null, null, 0, 0, 0, null, true, null);
        var applied = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, List.of(row), 0, "fix", false, true,
                            0, null, null, null, 0, 0, 0, null, false, null);
        var editingLines = plainLines(layout.render(editing, 80, 10));
        var appliedLines = plainLines(layout.render(applied, 80, 10));

        assertAll(
                            () -> assertTrue(editingLines.stream().anyMatch(line -> line.contains("\u258f")),
                                                editingLines.toString()),
                            () -> assertTrue(editingLines.stream()
                                                                    .anyMatch(line -> line.contains("Enter apply") && line.contains("Esc clear")),
                                                editingLines.toString()),
                            () -> assertFalse(appliedLines.stream().anyMatch(line -> line.contains("Enter apply")),
                                                appliedLines.toString()),
                            () -> assertFalse(appliedLines.stream().anyMatch(line -> line.contains("\u258f")),
                                                appliedLines.toString()));
    }

    @Test
    @DisplayName("a filter without a match writes what it found and how to get back (CR2-060)")
    void filterNoMatchNamesIt() {
        var screen = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, List.of(), -1, "zzz", false, true,
                            0, null, null, null, 0, 0, 0, null, false, null);
        var lines = plainLines(layout.render(screen, 80, 10));

        assertAll(
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Nothing matches zzz.")),
                                                lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Esc clears the filter")),
                                                lines.toString()));
    }

    @Test
    @DisplayName("a view that holds a message alone has no selection and offers no Enter (CR2-352)")
    void messageOnlyViewHasNoSelection() {
        var level = new ProjectsOverviewLevel(List.of());
        var rows = level.rows("en", Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"),
                            ZoneOffset.UTC));
        var stack = new TuiViewStack();
        stack.push(TuiLevel.root(TuiLevel.Kind.OVERVIEW, "Overview"), rows, null);
        var screen = new TuiScreen("Overview", TuiLevel.Kind.OVERVIEW, stack.visibleRows(), -1, "", false, true, 0);
        var rendered = layout.render(screen, 80, 12);
        var footer = plainLines(List.of(rendered.getLast())).getFirst();

        assertAll(
                            () -> assertEquals(-1, stack.selectedIndex()),
                            () -> assertTrue(rendered.stream().noneMatch(line -> line.toString().startsWith("\u203a")),
                                                rendered.toString()),
                            () -> assertFalse(footer.contains("Enter open"), footer),
                            () -> assertFalse(footer.contains("move"), footer),
                            () -> assertTrue(footer.contains("leave"), footer));
    }

    @Test
    @DisplayName("a message below the last row is drawn with it where the list is longer than the screen (CR2-352)")
    void trailingMessageIsReached() {
        var rows = new ArrayList<TuiRow>();
        for (int index = 1; index <= 40; index++) {
            rows.add(TuiRow.leaf("line-" + index, Generators.letterStrings(4, 9).next()));
        }
        var note = Generators.letterStrings(10, 20).next();
        rows.add(TuiRow.message("note", note));
        var screen = new TuiScreen("Changes", TuiLevel.Kind.PLAN_CHANGES, rows, 39, "", false, true, 0);

        var drawn = plainLines(layout.render(screen, 80, 24));

        assertTrue(drawn.stream().anyMatch(line -> line.contains(note)), String.join("\n", drawn));
    }

    @Test
    @DisplayName("a plan view that holds a message alone still names its actions (CR2-352)")
    void messageOnlyPlanNamesItsActions() {
        var screen = new TuiScreen("Plan", TuiLevel.Kind.PLAN, List.of(TuiRow.message("note", "nothing")), -1, "",
                            false, true, 0);

        var footer = plainLines(layout.render(screen, 200, 24)).getLast();

        assertAll(
                            () -> assertTrue(footer.contains("a actions"), footer),
                            () -> assertFalse(footer.contains("Enter open"), footer));
    }

    @Test
    @DisplayName("at 80 columns the help overlay never parts a key from what it does")
    void helpKeepsAKeyWithItsWord() {
        var screen = new TuiScreen("Overview", TuiLevel.Kind.OVERVIEW, List.of(TuiRow.leaf("row", "row")), 0, "",
                            true, true, 0);

        var box = String.join("\n", plainLines(layout.render(screen, 80, 24)));

        assertTrue(box.contains("/ filter"), box);
    }

    @Test
    @DisplayName("draws exactly the terminal's height in lines")
    void drawsExactHeight() {
        var lines = layout.render(screen(0, 3), 120, 30);
        assertAll(
                            () -> assertEquals(30, lines.size()),
                            () -> assertEquals(4, layout.render(screen(0, 0), 120, 1).size())
        );
    }

    private static TuiScreen withCounts(int needs, int runs, int paused, boolean connected) {
        return new TuiScreen("Running work \u00b7 projects", TuiLevel.Kind.OVERVIEW,
                            List.of(TuiRow.leaf("a", "alpha")), 0, "", false, connected, 0, null, null, null,
                            needs, runs, paused, false);
    }

    @Test
    @DisplayName("the header carries the brand and the place, and draws nothing while connected")
    void headerAndBadge() {
        var header = layout.render(screen(0, 3), 120, 10).getFirst().toString();
        assertAll(
                            () -> assertTrue(header.startsWith("plan-marshall  Running work \u00b7 projects"), header),
                            () -> assertFalse(header.contains("connected"), header),
                            () -> assertFalse(header.contains("\u25cf"), header)
        );
    }

    @Test
    @DisplayName("the counts are drawn right-aligned when they fit and left out when the place wins")
    void countsWhenTheyFit() {
        var fitted = layout.render(withCounts(18, 3, 2, true), 120, 10).getFirst().toString().stripTrailing();
        var narrow = layout.render(withCounts(18, 3, 2, true), 40, 10).getFirst().toString();
        assertAll(
                            () -> assertTrue(fitted.endsWith("!18 \u25b63 \u20162"), fitted),
                            () -> assertFalse(narrow.contains("!18"), narrow),
                            () -> assertTrue(narrow.contains("Running work"), narrow)
        );
    }

    @Test
    @DisplayName("the breadcrumb is cut from the left by whole segments")
    void breadcrumbCutFromTheLeft() {
        var screen = new TuiScreen("pm-mcp-clients \u203a relay-hardening \u203a fix-relay \u203a execute",
                            TuiLevel.Kind.PLAN, List.of(TuiRow.leaf("a", "alpha")), 0, "", false, true, 0);
        var header = layout.render(screen, 50, 10).getFirst().toString().stripTrailing();
        assertAll(
                            () -> assertTrue(header.contains("\u2026 \u203a "), header),
                            () -> assertTrue(header.endsWith(" \u203a execute"), header),
                            () -> assertFalse(header.contains("pm-mcp-clients"), header)
        );
    }

    @Test
    @DisplayName("under ASCII the breadcrumb is split before conversion and keeps hyphenated names whole")
    void asciiBreadcrumbKeepsMostSpecificSegments() {
        var screen = new TuiScreen("pm-mcp-clients \u203a relay-hardening \u203a fix-relay \u203a execute",
                            TuiLevel.Kind.PLAN, List.of(TuiRow.leaf("a", "alpha")), 0, "", false, true, 0);
        var ascii = new TuiLayout("en", true);
        var header = ascii.render(screen, 60, 10).getFirst().toString().stripTrailing();

        assertAll(
                            () -> assertTrue(header.codePoints().noneMatch(codePoint -> codePoint > 0x7F), header),
                            () -> assertTrue(header.endsWith("relay-hardening > fix-relay > execute"), header),
                            () -> assertTrue(header.contains("... > "), header),
                            () -> assertTrue(TuiLayout.displayWidth(header) <= 60, header)
        );
    }

    @Test
    @DisplayName("the header never runs past a width narrower than its badge")
    void headerFitsATinyWidth() {
        var disconnected = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW,
                            List.of(TuiRow.leaf("a", "alpha")), 0, "", false, false, 0);

        for (int columns : List.of(4, 6, 10, 20)) {
            var header = layout.render(disconnected, columns, 8).getFirst().toString();
            assertTrue(TuiLayout.displayWidth(header) <= columns - 1,
                                columns + " columns overflow: " + header);
        }
    }

    @Test
    @DisplayName("a disconnected view says reconnecting instead")
    void disconnectedBadge() {
        var disconnected = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW,
                            List.of(TuiRow.leaf("a", "alpha")), 0, "", false, false, 0);
        var header = layout.render(disconnected, 120, 10).getFirst().toString().stripTrailing();
        assertAll(
                            () -> assertTrue(header.endsWith("\u2717 reconnecting"), header),
                            () -> assertFalse(header.contains("\u25cb"), header)
        );
    }

    @Test
    @DisplayName("operator.overview.connected is removed from the catalogue")
    void connectedKeyRemoved() {
        assertFalse(MessageCatalogue.hasKey("en", "operator.overview.connected"));
        assertFalse(MessageCatalogue.hasKey("de", "operator.overview.connected"));
    }

    @Test
    @DisplayName("the selected row is marked and drawn inverted, the others are not")
    void selectedRowIsMarkedAndInverted() {
        var lines = layout.render(screen(1, 3), 120, 12);
        var selected = lines.stream().filter(line -> line.toString().contains("row number 1"))
                            .findFirst().orElseThrow();
        var other = lines.stream().filter(line -> line.toString().contains("row number 2"))
                            .findFirst().orElseThrow();
        var selectedCells = AnsiScreen.parse(selected.toAnsi(), 119, 1).cellStyles().getFirst();
        assertAll(
                            () -> assertTrue(selected.toString().startsWith("\u203a "), selected.toString()),
                            () -> assertTrue(selectedCells.stream().allMatch(AnsiScreen.CellStyle::reverse),
                                                selected.toAnsi()),
                            () -> assertFalse(other.toAnsi().contains("[7m"), other.toAnsi())
        );
    }

    @Test
    @DisplayName("a banner stands below the header without changing the height")
    void bannerBelowHeader() {
        var withBanner = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, screen(0, 3).rows(), 0, "",
                            false, true, 0, null, null, "Stopping when what runs is done \u00b7 2 left");
        var lines = layout.render(withBanner, 120, 12);
        assertAll(
                            () -> assertEquals(12, lines.size()),
                            () -> assertTrue(lines.get(0).toString().contains("Running work")),
                            () -> assertTrue(lines.get(1).toString().contains("\u2500")),
                            () -> assertTrue(lines.get(2).toString().contains("Stopping when what runs is done"))
        );
    }

    @Test
    @DisplayName("the footer comes from the key registry")
    void footerFromRegistry() {
        var footer = layout.render(screen(0, 2), 120, 10).getLast().toString();
        assertAll(
                            () -> assertTrue(footer.contains("move"), footer),
                            () -> assertTrue(footer.contains("open"), footer),
                            () -> assertTrue(footer.contains("3 reports"), footer)
        );
    }

    @Nested
    @DisplayName("where a menu is drawn")
    class MenuPlace {

        private List<String> render(TuiMenu menu, int selected) {
            var base = screen(selected, 3);
            var withMenu = new TuiScreen(base.breadcrumb(), base.kind(), base.rows(), selected, "", false, true, 0,
                                null, menu, null);
            return layout.render(withMenu, 120, 20).stream().map(Object::toString).toList();
        }

        private static int indexOf(List<String> lines, String text) {
            for (int index = 0; index < lines.size(); index++) {
                if (lines.get(index).contains(text)) {
                    return index;
                }
            }
            throw new AssertionError("no line holds " + text + ": " + lines);
        }

        private static TuiMenu menu(String subjectRowId) {
            return TuiMenu.opening(subjectRowId, List.of(TuiMenuEntry.enabled("x", "pause", "Pause the work")));
        }

        @Test
        @DisplayName("a menu below its subject row, wherever the selection is")
        void belowItsSubject() {
            var lines = render(menu("row-2"), 0);

            assertTrue(indexOf(lines, "Pause the work") > indexOf(lines, "row number 2"), lines.toString());
        }

        @Test
        @DisplayName("a menu whose subject row is not shown is drawn below the selected row")
        void subjectNotShown() {
            var lines = render(menu("row-hidden"), 1);

            var menuLine = indexOf(lines, "Pause the work");
            assertTrue(menuLine > indexOf(lines, "row number 1"), lines.toString());
            assertTrue(menuLine < indexOf(lines, "row number 2"), lines.toString());
        }

        @Test
        @DisplayName("a menu of no row without a selection is drawn below the last row")
        void noSubjectNoSelection() {
            var lines = render(menu(null), -1);

            assertTrue(indexOf(lines, "Pause the work") > indexOf(lines, "row number 2"), lines.toString());
        }
    }

    @Test
    @DisplayName("the view needs at least 20 rows and the too-small text exists in both languages")
    void minimumHeightIsTwentyRows() {
        assertAll(
                            () -> assertEquals(20, TuiLayout.MIN_ROWS),
                            () -> assertTrue(MessageCatalogue.hasKey("en",
                                                "operator.tui.unavailable.too_small")),
                            () -> assertTrue(MessageCatalogue.hasKey("de",
                                                "operator.tui.unavailable.too_small"))
        );
    }

    @Test
    @DisplayName("each full-screen view declares its own literal minimum width")
    void eachViewNeedsItsOwnWidth() {
        assertAll(
                            () -> assertEquals(60, TuiLayout.needed(TuiLayout.View.OVERVIEW)),
                            () -> assertEquals(60, TuiLayout.needed(TuiLayout.View.PLAN)),
                            () -> assertEquals(60, TuiLayout.needed(TuiLayout.View.PROJECTS)),
                            () -> assertEquals(60, TuiLayout.needed(TuiLayout.View.EPIC)),
                            () -> assertEquals(70, TuiLayout.needed(TuiLayout.View.REPORTS)),
                            () -> assertEquals(60, TuiLayout.needed(TuiLayout.View.SYSTEM)),
                            () -> assertTrue(Arrays.stream(TuiLayout.View.values()).map(TuiLayout::needed).distinct()
                                                .count() > 1, "every view must not answer the same width"));
    }

    @Nested
    @DisplayName("width thresholds")
    class Widths {

        private boolean detailsVisible(int width) {
            return layout.render(screen(0, 2), width, 12).stream()
                                .anyMatch(line -> line.toString().contains("details of row 0"));
        }

        @Test
        @DisplayName("100 columns and more draw the details line")
        void wideDrawsDetails() {
            assertTrue(detailsVisible(120));
            assertTrue(detailsVisible(TuiLayout.DETAIL_COLUMNS));
        }

        @Test
        @DisplayName("below 100 columns the details line is left out")
        void narrowOmitsDetails() {
            assertFalse(detailsVisible(99));
            assertFalse(detailsVisible(TuiLayout.COMPACT_COLUMNS));
            assertFalse(detailsVisible(TuiLayout.MIN_COLUMNS));
        }

        @Test
        @DisplayName("the system view draws its details from 80 columns on")
        void systemDrawsDetailsFromEighty() {
            var row = new TuiRow("sys:runtime", List.of(TuiSegment.plain("Runtime   running")), "memory 412 MB",
                                false, true);
            var system = new TuiScreen("System \u00b7 pm-mcpd 0.9.1", TuiLevel.Kind.SYSTEM, List.of(row), 0, "",
                                false, true, 0);
            var wide = layout.render(system, TuiLayout.COMPACT_COLUMNS, 12).stream()
                                .map(Object::toString).toList();
            var narrow = layout.render(system, TuiLayout.COMPACT_COLUMNS - 1, 12).stream()
                                .map(Object::toString).toList();
            assertAll(
                                () -> assertTrue(wide.stream().anyMatch(line -> line.contains("memory 412 MB")),
                                                    wide.toString()),
                                () -> assertFalse(narrow.stream().anyMatch(line -> line.contains("memory 412 MB")),
                                                    narrow.toString())
            );
        }
    }

    @Test
    @DisplayName("a body longer than the screen says how many rows are above and below")
    void scrollIndicators() {
        var lines = layout.render(screen(20, 40), 120, 12);
        var text = String.join("\n", lines.stream().map(Object::toString).toList());
        assertAll(
                            () -> assertTrue(text.contains("more"), text),
                            () -> assertTrue(text.contains("more above"), text),
                            () -> assertTrue(text.contains("more below"), text)
        );
    }

    @Test
    @DisplayName("the scroll indicators never hide the selected row")
    void indicatorsKeepSelectionVisible() {
        for (int selected : List.of(0, 25, 39)) {
            var text = String.join("\n", layout.render(screen(selected, 40), 80, 12).stream()
                                .map(Object::toString).toList());
            assertTrue(text.contains("\u203a row number " + selected), text);
        }
    }

    @Test
    @DisplayName("a body of one or two lines shows the selected row without scroll indicators")
    void shortBodyHasNoIndicators() {
        for (int terminalRows : List.of(5, 6)) {
            var lines = layout.render(screen(7, 40), 80, terminalRows).stream().map(Object::toString).toList();
            var body = lines.subList(2, lines.size() - 2);

            assertAll(
                                () -> assertEquals(terminalRows - 4, body.size()),
                                () -> assertTrue(body.getLast().startsWith("\u203a row number 7"), body.toString()),
                                () -> assertTrue(body.stream().noneMatch(line -> line.contains("more")), body.toString())
            );
        }
    }

    @Test
    @DisplayName("a selected row taller than the body keeps its own first line in view")
    void tallRowKeepsItsFirstLine() {
        var rows = new ArrayList<TuiRow>();
        rows.add(TuiRow.leaf("above", "the row above"));
        rows.add(new TuiRow("tall", List.of(TuiSegment.plain("the tall row")),
                            "detail one\ndetail two\ndetail three\ndetail four", false, true));
        rows.add(TuiRow.leaf("below", "the row below"));
        var tall = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, rows, 1, "", false, true, 0);

        var body = layout.render(tall, 120, 7).stream().map(Object::toString).toList().subList(2, 5);

        assertAll(
                            () -> assertTrue(body.get(0).contains("1 more"), body.toString()),
                            () -> assertTrue(body.get(1).startsWith("\u203a the tall row"), body.toString()),
                            () -> assertTrue(body.get(2).contains("more"), body.toString())
        );
    }

    @Test
    @DisplayName("a body too short for the help box stays blank instead of drawing half a box")
    void helpOverlayInATooShortBody() {
        var help = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, screen(0, 3).rows(), 0, "",
                            true, true, 0);

        var lines = layout.render(help, 120, 6).stream().map(Object::toString).toList();
        var body = lines.subList(2, 4);

        assertAll(
                            () -> assertEquals(6, lines.size()),
                            () -> body.forEach(line -> assertTrue(line.isBlank(), line))
        );
    }

    @Test
    @DisplayName("a help box with room for the keys only leaves the row's details out")
    void helpOverlayDropsDetailsFirst() {
        var help = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, screen(0, 3).rows(), 0, "",
                            true, true, 0);
        var groups = TuiKeyRegistry.helpGroups(TuiLevel.Kind.OVERVIEW, "en").size();

        var text = String.join("\n", layout.render(help, 120, groups + 6).stream().map(Object::toString).toList());

        assertAll(
                            () -> assertTrue(text.contains("│ move"), text),
                            () -> assertTrue(text.contains("└"), text),
                            () -> assertFalse(text.contains("details of row 0"), text)
        );
    }

    @Test
    @DisplayName("the filter bar shows the filter text")
    void filterBar() {
        var filtered = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW,
                            List.of(TuiRow.leaf("a", "alpha")), 0, "alp", false, true, 0);
        var body = layout.render(filtered, 120, 12).get(2).toString();
        assertTrue(body.startsWith("/ alp"), body);
    }

    @Test
    @DisplayName("the help overlay is a box with the grouped keys, the row's details and an Esc close footer")
    void helpOverlay() {
        var help = new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW, screen(0, 3).rows(), 0, "",
                            true, true, 0);
        var lines = layout.render(help, 120, 20).stream().map(Object::toString).toList();
        var text = String.join("\n", lines);
        var box = lines.stream().filter(line -> line.startsWith("\u250c") || line.startsWith("\u2502")
                            || line.startsWith("\u2514")).toList();
        assertAll(
                            () -> assertTrue(text.contains("\u250c keys "), text),
                            () -> assertTrue(text.contains("\u2502 move"), text),
                            () -> assertTrue(text.contains("\u2502 open"), text),
                            () -> assertTrue(text.contains("\u2502 actions"), text),
                            () -> assertTrue(text.contains("\u2502 views"), text),
                            () -> assertTrue(text.contains("\u2502 leave"), text),
                            () -> assertTrue(text.contains("details of row 0"), text),
                            () -> assertTrue(box.size() >= 7, text),
                            () -> box.forEach(line -> assertEquals(119, TuiLayout.displayWidth(line), line)),
                            () -> assertEquals(TuiKeyRegistry.helpFooter("en"), lines.getLast().strip())
        );
    }

    @Test
    @DisplayName("at 60 columns the help overlay wraps its groups instead of cutting a key")
    void helpOverlayAtSixtyColumns() {
        var help = new TuiScreen("All projects", TuiLevel.Kind.PROJECTS, screen(0, 3).rows(),
                            0, "", true, true, 0);
        var lines = layout.render(help, 60, 24).stream().map(Object::toString).toList();
        var box = lines.stream().filter(line -> line.startsWith("\u2502")).toList();
        var tokens = box.stream()
                            .flatMap(line -> Arrays.stream(line.replace("\u2502", " ").split("\\s+")))
                            .filter(token -> !token.isEmpty())
                            .collect(Collectors.toSet());

        assertAll(
                            () -> assertTrue(box.stream().noneMatch(line -> line.contains("\u2026")),
                                                String.join("\n", box)),
                            () -> assertTrue(box.stream().anyMatch(line -> line.startsWith("\u2502     ")),
                                                "no group wrapped:\n" + String.join("\n", box)),
                            () -> TuiKeyRegistry.bindings(TuiLevel.Kind.PROJECTS).stream()
                                                .map(binding -> TuiKeyRegistry.displayOf(binding.trigger()))
                                                .forEach(display -> assertTrue(tokens.contains(display),
                                                                    "the overlay does not name " + display))
        );
    }

    @Test
    @DisplayName("the help overlay renders on a terminal narrower than its continuation indent")
    void helpOverlayAtATinyWidth() {
        var help = new TuiScreen("All projects", TuiLevel.Kind.PROJECTS, screen(0, 3).rows(),
                            0, "", true, true, 0);

        var lines = layout.render(help, 12, 10);

        assertAll(
                            () -> assertEquals(10, lines.size()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.toString().contains("\u250c")),
                                                String.join("\n", lines.toString()))
        );
    }

    @Test
    @DisplayName("at 80 columns every level's footer keeps its priority keys and names ? help or ? more")
    void footersAtEightyColumns() {
        var overview = layout.render(new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW,
                            screen(0, 3).rows(), 0, "", false, true, 5), 80, 24).getLast().toString().strip();
        var activity = layout.render(new TuiScreen("fix-relay", TuiLevel.Kind.PLAN_ACTIVITY,
                            screen(0, 3).rows(), 0, "", false, true, 0), 80, 24).getLast().toString().strip();
        var plan = layout.render(new TuiScreen("fix-relay", TuiLevel.Kind.PLAN, screen(0, 3).rows(),
                                                0, "", false, true, 0, TuiKeyRegistry.footer(TuiLevel.Kind.PLAN, "en", 0)),
                            80, 24).getLast().toString().strip();
        var wide = layout.render(new TuiScreen("Running work", TuiLevel.Kind.OVERVIEW,
                            screen(0, 3).rows(), 0, "", false, true, 5), 200, 24).getLast().toString().strip();

        assertAll(
                            () -> assertTrue(overview.contains("q leave"), overview),
                            () -> assertTrue(overview.contains("?"), overview),
                            () -> assertTrue(overview.contains("? help"),
                                                "all overview cells fit at 80 columns: " + overview),
                            () -> assertFalse(overview.contains("? more"),
                                                "a footer that left nothing out advertises no ? more: " + overview),
                            () -> assertTrue(activity.contains("Enter open"), activity),
                            () -> assertTrue(activity.contains("a actions"), activity),
                            () -> assertTrue(activity.contains("? help"), activity),
                            () -> assertFalse(activity.contains("? more"),
                                                "the activity's footer fits, so it keeps ? help: " + activity),
                            () -> assertTrue(activity.contains("q leave"), activity),
                            () -> assertTrue(plan.contains("Enter open"), plan),
                            () -> assertTrue(plan.contains("Esc back"), plan),
                            () -> assertTrue(plan.contains("a actions"), plan),
                            () -> assertTrue(plan.contains("q leave"),
                                                "q leave stays in the plan view's 80-column footer: " + plan),
                            () -> assertTrue(plan.contains("?"), "the ? key is present, as ? more: " + plan),
                            () -> assertTrue(plan.contains("? more"),
                                                "a footer that left cells out names them: " + plan),
                            () -> assertFalse(plan.contains("? help"),
                                                "? more stands for the ? key: no second ? help takes its room: " + plan),
                            () -> assertTrue(wide.contains("? help"), wide),
                            () -> assertFalse(wide.contains("? more"),
                                                "a footer that left nothing out advertises no ? more: " + wide),
                            () -> assertFalse(plan.contains("\u2026"), plan),
                            () -> assertFalse(overview.contains("\u2026"), overview),
                            () -> assertFalse(activity.contains("\u2026"), activity)
        );
    }

    @Nested
    @DisplayName("styled segments")
    class Segments {

        private TuiRow twoSegments() {
            return new TuiRow("styled", List.of(
                                TuiSegment.styled("! ", Style.Role.ATTENTION),
                                TuiSegment.plain("pm-mcp-clients "),
                                TuiSegment.styled("\u2713 done", Style.Role.DONE)), null, true, false);
        }

        @Test
        @DisplayName("pads to the cell width on the visible text of every segment, never on a role")
        void padsOnTheVisibleText() {
            var line = onlyRow(layout, twoSegments(), -1, 60).toString();

            assertAll(
                                () -> assertEquals(59, TuiLayout.displayWidth(line), line),
                                () -> assertFalse(line.contains("\u001b"), line),
                                () -> assertTrue(line.startsWith("  ! pm-mcp-clients \u2713 done"), line)
            );
        }

        @Test
        @DisplayName("truncation cuts the visible text at the right edge and keeps the segment order")
        void truncationKeepsTheSegmentOrder() {
            var row = new TuiRow("long", List.of(
                                TuiSegment.plain("alpha "),
                                TuiSegment.styled("beta gamma delta", Style.Role.DONE)), null, false, false);

            var line = onlyRow(layout, row, -1, 20).toString();

            assertAll(
                                () -> assertTrue(line.contains("alpha"), line),
                                () -> assertTrue(line.indexOf("alpha") < line.indexOf("beta"), line),
                                () -> assertTrue(line.contains("\u2026"), line),
                                () -> assertTrue(TuiLayout.displayWidth(line) <= 19, line)
            );
        }

        @Test
        @DisplayName("the ASCII table's cut suffix fits the cell width")
        void asciiSuffixFits() {
            var asciiLayout = new TuiLayout("en", true);
            var row = new TuiRow("long", List.of(
                                TuiSegment.plain("alpha "),
                                TuiSegment.styled("beta gamma delta", Style.Role.DONE)), null, false, false);

            var line = onlyRow(asciiLayout, row, -1, 20).toString();

            assertAll(
                                () -> assertTrue(line.endsWith("..."), line),
                                () -> assertTrue(TuiLayout.displayWidth(line) <= 19, line),
                                () -> assertTrue(line.codePoints().noneMatch(codePoint -> codePoint > 0x7F), line)
            );
        }

        @Test
        @DisplayName("a selected row is inverted across all its segments, a deselected one is not")
        void selectionInvertsEverySegment() {
            var row = new TuiRow("sel", List.of(
                                TuiSegment.plain("one "),
                                TuiSegment.styled("two", Style.Role.DONE)), null, false, false);

            var selected = onlyRow(layout, row, 0, 40);
            var deselected = onlyRow(layout, row, -1, 40);
            var cells = AnsiScreen.parse(selected.toAnsi(), 40, 1).cellStyles().getFirst();
            // The selected line is "› one two": the marker at 0, "one" from 2, "two" from 6.
            assertAll(
                                () -> assertTrue(cells.get(0).reverse(), selected.toAnsi()),
                                () -> assertTrue(cells.get(3).reverse(), selected.toAnsi()),
                                () -> assertTrue(cells.get(7).reverse(), selected.toAnsi()),
                                () -> assertTrue(cells.get(20).reverse(),
                                                    "the padding of the selection: " + selected.toAnsi()),
                                () -> assertTrue(cells.stream().allMatch(cell -> cell.colour() < 0),
                                                    "the selection takes no role colour: " + selected.toAnsi()),
                                () -> assertTrue(cells.stream().noneMatch(AnsiScreen.CellStyle::dim),
                                                    "the selection carries no faint: " + selected.toAnsi()),
                                () -> assertFalse(deselected.toAnsi().contains("[7m"), deselected.toAnsi())
            );
        }

        @Test
        @DisplayName("an unstyled row draws exactly the text it drew before the segment model")
        void unstyledRowIsUnchanged() {
            var line = onlyRow(layout, TuiRow.leaf("plain", "row number 0 title"), -1, 80).toString();

            assertEquals("  row number 0 title", line.stripTrailing());
        }

        @Test
        @DisplayName("the rule is faint when attributes are on, no text is faint")
        void ruleIsFaintNoTextIs() {
            var lines = layout.render(oneRow(TuiRow.leaf("r", "row number 1"), -1), 120, 8);
            var rule = AnsiScreen.parse(lines.get(1).toAnsi(), 119, 1).cellStyles().getFirst();
            var textCells = AnsiScreen.parse(lines.get(2).toAnsi(), 119, 1).cellStyles().getFirst();

            assertAll(
                                () -> assertEquals("\u2500".repeat(119), lines.get(1).toString()),
                                () -> assertTrue(rule.stream().allMatch(AnsiScreen.CellStyle::dim)),
                                () -> assertTrue(textCells.stream().noneMatch(AnsiScreen.CellStyle::dim))
            );
        }

        @Test
        @DisplayName("NO_COLOR keeps the rule faint and drops all role colour")
        void noColorKeepsRuleFaint() {
            var noColor = new TuiLayout("en", false, Style.forEnvironment(true, Map.of("NO_COLOR", "1"), "xterm"));
            var lines = noColor.render(screen(0, 3), 120, 8);
            var rule = AnsiScreen.parse(lines.get(1).toAnsi(), 119, 1).cellStyles().getFirst();
            var all = lines.stream()
                                .flatMap(line -> AnsiScreen.parse(line.toAnsi(), 119, 1).cellStyles().getFirst().stream())
                                .toList();

            assertAll(
                                () -> assertTrue(rule.stream().allMatch(AnsiScreen.CellStyle::dim)),
                                () -> assertTrue(all.stream().allMatch(cell -> cell.colour() < 0)),
                                () -> assertTrue(all.stream().anyMatch(AnsiScreen.CellStyle::reverse),
                                                    "the selected row stays reverse video")
            );
        }

        @Test
        @DisplayName("a dumb terminal renders no SGR attribute at all")
        void dumbRendersNoAttributes() {
            var dumb = new TuiLayout("en", false, Style.forEnvironment(true, Map.of(), "dumb"));
            var lines = dumb.render(screen(0, 3), 120, 8);

            assertTrue(lines.stream().allMatch(line -> line.toAnsi().indexOf('\u001b') < 0),
                                lines.stream().map(AttributedString::toAnsi).toList().toString());
        }

        @Test
        @DisplayName("a details line is drawn in the default foreground, not dim")
        void detailsAreNotDim() {
            var row = new TuiRow("d", List.of(TuiSegment.plain("the row")), "the details", false, false);

            var lines = layout.render(oneRow(row, -1), 120, 8);
            var detailsLine = lines.stream()
                                .filter(line -> line.toString().contains("the details"))
                                .findFirst()
                                .orElseThrow();
            var cells = AnsiScreen.parse(detailsLine.toAnsi(), 119, 1).cellStyles().getFirst();

            assertAll(
                                () -> assertFalse(cells.get(6).dim(), detailsLine.toAnsi()),
                                () -> assertFalse(cells.get(0).dim(),
                                                    "the indent is not dim either: " + detailsLine.toAnsi())
            );
        }

        @Test
        @DisplayName("the role of a segment colours only a leading glyph, its text stays the default")
        void rolesAreAttributes() {
            var row = new TuiRow("roles", List.of(TuiSegment.styled("\u2713 done", Style.Role.DONE)), null,
                                false, false);

            var line = onlyRow(layout, row, -1, 40);
            var cells = AnsiScreen.parse(line.toAnsi(), 40, 1).cellStyles().getFirst();
            var text = line.toString().stripTrailing();

            assertAll(
                                () -> assertEquals("  \u2713 done", text),
                                () -> assertEquals(2, cells.get(2).colour(), text),
                                () -> assertEquals(-1, cells.get(4).colour(), "text is not coloured: " + text),
                                () -> assertFalse(cells.get(20).bold(), text)
            );
        }

        @Test
        @DisplayName("ASCII conversion keeps a colour role on the converted glyph only")
        void asciiKeepsRoleOnConvertedGlyph() {
            var ascii = new TuiLayout("en", true);
            var row = new TuiRow("roles", List.of(TuiSegment.styled("\u2713 done", Style.Role.DONE)), null,
                                false, false);
            var laidOut = TuiRow.laidOut("laid", RowLayout.builder()
                                .state("\u2713 done", Style.Role.DONE).title("row").build(), null);

            var line = onlyRow(ascii, row, -1, 40);
            var cells = AnsiScreen.parse(line.toAnsi(), 40, 1).cellStyles().getFirst();
            var gridLine = onlyRow(ascii, laidOut, -1, 40);
            var gridCells = AnsiScreen.parse(gridLine.toAnsi(), 40, 1).cellStyles().getFirst();
            var plainWord = new TuiRow("word", List.of(TuiSegment.styled("+ word", Style.Role.DONE)),
                                null, false, false);
            var preConverted = TuiRow.laidOut("pre", RowLayout.builder()
                                .state("+ done", Style.Role.DONE).title("row").build(), null);
            var wordLine = onlyRow(ascii, plainWord, -1, 40);
            var wordCells = AnsiScreen.parse(wordLine.toAnsi(), 40, 1).cellStyles().getFirst();
            var preLine = onlyRow(ascii, preConverted, -1, 40);
            var preCells = AnsiScreen.parse(preLine.toAnsi(), 40, 1).cellStyles().getFirst();

            assertAll(
                                () -> assertEquals("  + done", line.toString().stripTrailing()),
                                () -> assertEquals(2, cells.get(2).colour(), line.toAnsi()),
                                () -> assertEquals(-1, cells.get(4).colour(), line.toAnsi()),
                                () -> assertEquals("  + done row", gridLine.toString().stripTrailing()),
                                () -> assertEquals(2, gridCells.get(2).colour(), gridLine.toAnsi()),
                                () -> assertEquals(-1, gridCells.get(4).colour(), gridLine.toAnsi()),
                                () -> assertEquals("  + done row", preLine.toString().stripTrailing()),
                                () -> assertEquals(2, preCells.get(2).colour(), preLine.toAnsi()),
                                () -> assertEquals(-1, preCells.get(4).colour(), preLine.toAnsi()),
                                () -> assertEquals("  + word", wordLine.toString().stripTrailing()),
                                () -> assertTrue(wordCells.stream().allMatch(cell -> cell.colour() < 0),
                                                    wordLine.toAnsi())
            );
        }

        @Test
        @DisplayName("under ASCII the connected header colours its converted glyph only")
        void asciiHeaderColoursTheConvertedGlyph() {
            var ascii = new TuiLayout("en", true);
            var header = ascii.render(withCounts(18, 3, 2, true), 120, 8).getFirst();
            var text = header.toString();
            int needs = text.indexOf("!18");
            int runs = text.indexOf(">>3");
            var cells = AnsiScreen.parse(header.toAnsi(), 119, 1).cellStyles().getFirst();

            assertAll(
                                () -> assertTrue(needs >= 0, text),
                                () -> assertTrue(runs >= 0, text),
                                () -> assertEquals(3, cells.get(needs).colour(), header.toAnsi()),
                                () -> assertEquals(-1, cells.get(needs + 1).colour(), header.toAnsi()),
                                () -> assertEquals(6, cells.get(runs).colour(), header.toAnsi())
            );
        }
    }

    @Nested
    @DisplayName("truncation")
    class Truncation {

        @Test
        @DisplayName("cuts at the column budget and ends in an ellipsis")
        void cutsWithEllipsis() {
            assertAll(
                                () -> assertEquals("hello w\u2026", TuiLayout.truncate("hello world", 8)),
                                () -> assertEquals("abc", TuiLayout.truncate("abc", 10)),
                                () -> assertEquals("\u2026", TuiLayout.truncate("abc", 1)),
                                () -> assertEquals("", TuiLayout.truncate("abc", 0))
            );
        }

        @Test
        @DisplayName("never splits a surrogate pair")
        void keepsSurrogatePairs() {
            var truncated = TuiLayout.truncate("\uD83D\uDE00\uD83D\uDE00", 3);
            assertEquals("\uD83D\uDE00\u2026", truncated);
            assertEquals(3, TuiLayout.displayWidth(truncated));
        }

        @ParameterizedTest(name = "{0} letters of a folder, {1} columns")
        @CsvSource({"8, 22, true", "0, 18, true", "0, 6, false"})
        @DisplayName("shortens a path in its folders and keeps the file's name")
        void keepsTheNameOfAPath(int folder, int columns, boolean named) {
            var name = Generators.letterStrings(9, 9).next() + ".java";
            var path = "src/" + (folder == 0 ? "" : Generators.letterStrings(folder, folder).next() + "/") + name;

            var shown = TuiLayout.truncatePath(path, columns);

            assertAll(
                                () -> assertEquals(named, shown.endsWith("/" + name), shown),
                                () -> assertEquals(path.length() > columns, shown.contains("\u2026"), shown),
                                () -> assertTrue(TuiLayout.displayWidth(shown) <= columns, shown));
        }

        @Test
        @DisplayName("a line break in a file's name never splits the row of a shortened path")
        void sanitizesTheNameOfAPath() {
            var folder = Generators.letterStrings(40, 60).next();
            var name = Generators.letterStrings(3, 5).next();

            var shown = TuiLayout.truncatePath(folder + "/" + name + "\n" + name, 20);

            assertAll(
                                () -> assertTrue(shown.endsWith("\u2026/" + name + " " + name), shown),
                                () -> assertEquals(20, TuiLayout.displayWidth(shown), shown));
        }

        @Test
        @DisplayName("counts a wide glyph as two columns and never splits it")
        void countsWideGlyphs() {
            var truncated = TuiLayout.truncate("\u6f22\u5b57\u6f22", 4);
            assertTrue(truncated.startsWith("\u6f22"), truncated);
            assertTrue(TuiLayout.displayWidth(truncated) <= 4, truncated);
            assertEquals(2, TuiLayout.displayWidth("\u6f22"));
            assertEquals(2, TuiLayout.displayWidth("\uD83D\uDE00"));
        }

        @Test
        @DisplayName("sanitizes control sequences and line breaks before it cuts")
        void sanitizesBeforeCutting() {
            assertAll(
                                () -> assertEquals("ab", TuiLayout.sanitizeCell("a\u001b[31mb")),
                                () -> assertEquals("a b", TuiLayout.sanitizeCell("a\nb")),
                                () -> assertEquals("ab  ", TuiLayout.pad("ab", 4))
            );
        }
    }

    @Test
    @DisplayName("the lines of a message are counted in the glyphs the view is drawn with")
    void messageLinesAreCountedInTheGlyphsDrawn() {
        var words = Generators.integers(4, 9).next();
        var text = "relay ".repeat(words) + "\u00fc";
        var message = List.of(TuiRow.message("refusal", text));
        // The text fills its line; the ASCII form of its last letter is one column wider.
        int columns = text.length() + 3;

        assertAll(
                            () -> assertEquals(1, TuiLayout.messageLineCount(message, columns, false)),
                            () -> assertEquals(2, TuiLayout.messageLineCount(message, columns, true)));
    }

    @Test
    @DisplayName("a long warning goes on the next line as well and keeps its sign (CR2-352)")
    void longWarningIsWrapped() {
        var message = String.join(" ", Stream.generate(Generators.letterStrings(6, 9)::next).limit(20).toList());
        var row = TuiRow.message("warning", List.of(TuiSegment.styled("! ", Style.Role.ATTENTION), TuiSegment.plain(message)));
        var screen = new TuiScreen("Activity", TuiLevel.Kind.PLAN_ACTIVITY, List.of(row), -1, "", false, true, 0);

        var drawn = plainLines(layout.render(screen, 80, 24)).stream().map(String::strip).collect(Collectors.joining(" "));

        assertTrue(drawn.contains("! " + message), drawn);
    }

    @Test
    @DisplayName("a message longer than the line goes on the next one, since no help shows it (CR2-352)")
    void longMessageIsWrapped() {
        var words = Stream.generate(Generators.letterStrings(6, 9)::next).limit(20).toList();
        var message = String.join(" ", words);
        var screen = new TuiScreen("Overview", TuiLevel.Kind.OVERVIEW, List.of(TuiRow.message("refusal", "  " + message),
                            TuiRow.leaf("row", "the row")), 1, "", false, true, 0);

        var drawn = plainLines(layout.render(screen, 80, 24));

        var text = drawn.stream().map(String::strip).collect(Collectors.joining(" "));
        assertAll(
                            () -> assertTrue(text.contains(message), String.join("\n", drawn)),
                            () -> assertTrue(text.contains("the row"), String.join("\n", drawn)),
                            () -> assertEquals(drawn.stream().filter(line -> words.stream().anyMatch(line::contains)).count(),
                                                TuiLayout.messageLineCount(screen.rows().subList(0, 1), 80, false)));
    }

    @Nested
    @DisplayName("the head above the rows and the links of a screen")
    class HeadAndLinks {

        private final String url = "https://example.org/" + Generators.letterStrings(3, 8).next() + "/pull/41";

        private TuiScreen screen(TuiHead head, List<TuiRow> rows, int selected) {
            return new TuiScreen("Plan", TuiLevel.Kind.PLAN, rows, selected, "", false, true, 0, null, null, null, 0, 0, 0,
                                null, false, head);
        }

        private List<TuiRow> manyRows(int count) {
            return IntStream.range(0, count).mapToObj(index -> TuiRow.openable("r" + index, "row " + index + ".", null)).toList();
        }

        @Test
        @DisplayName("the head stays while the rows scroll below it, and its right end is never cut (CR2-055)")
        void headStays() {
            var words = Generators.letterStrings(100, 120).next();
            var head = new TuiHead(List.of(new TuiHead.Line(List.of(TuiSegment.plain(words)), "12 min", null)));

            var lines = new TuiLayout("en", false).render(screen(head, manyRows(40), 39), 80, 20).stream()
                                .map(AttributedString::toString).toList();

            assertAll(
                                () -> assertEquals(20, lines.size()),
                                () -> assertTrue(lines.get(2).startsWith("  " + words.substring(0, 20)), lines.get(2)),
                                () -> assertTrue(lines.get(2).endsWith("\u2026  12 min"), lines.get(2)),
                                () -> assertTrue(lines.get(3).startsWith("\u2500"), lines.get(3)),
                                () -> assertTrue(lines.stream().anyMatch(line -> line.contains("row 39.")), lines.toString()),
                                () -> assertTrue(lines.stream().noneMatch(line -> line.contains("row 0.")), lines.toString()));
        }

        @Test
        @DisplayName("a screen page of the rows is shorter by the head and its rule")
        void pageIsShorterByTheHead() {
            var head = new TuiHead(List.of(new TuiHead.Line("a"), new TuiHead.Line("b")));

            assertAll(
                                () -> assertEquals(TuiLayout.pageRows(24, null) - 3, TuiLayout.pageRows(24, null, head)),
                                () -> assertEquals(TuiLayout.pageRows(24, null), TuiLayout.pageRows(24, null, null)));
        }

        @Test
        @DisplayName("a link stands where its whole word is drawn, in columns, also behind a wide letter (CR2-043)")
        void linkStandsAtItsWord() {
            var head = new TuiHead(List.of(new TuiHead.Line(List.of(TuiSegment.plain("\u6e2f #412 #41 x")), "", new TuiLink("#41", url))));
            var row = TuiRow.openable("r", "merged #41", null).linked(new TuiLink("#41", url));

            var links = new TuiLayout("en", false).frame(screen(head, List.of(row), 0), 80, 20).links();

            assertAll(
                                () -> assertEquals(2, links.size(), links.toString()),
                                () -> assertEquals(2, links.getFirst().line()),
                                () -> assertEquals(10, links.getFirst().column()),
                                () -> assertEquals("#41", links.getFirst().text().toString()),
                                () -> assertEquals(url, links.getFirst().url()));
        }

        @ParameterizedTest(name = "ascii {0}")
        @ValueSource(booleans = {false, true})
        @DisplayName("a number the cut leaves the beginning of is no link to another one")
        void cutNumberIsNoLink(boolean ascii) {
            var drawing = new TuiLayout("en", ascii);

            var links = IntStream.range(50, 80).boxed().flatMap(before -> drawing.frame(screen(null,
                                List.of(TuiRow.openable("r", "x".repeat(before) + " #412 and more", null).linked(new TuiLink("#41", url))), 0),
                                80, 20).links().stream()).toList();

            assertEquals(List.of(), links);
        }

        @Test
        @DisplayName("a word the line has no room for is no link")
        void cutWordIsNoLink() {
            var head = new TuiHead(List.of(new TuiHead.Line(List.of(TuiSegment.plain("x".repeat(90) + " #41")), "",
                                new TuiLink("#41", url))));

            assertEquals(List.of(), new TuiLayout("en", false).frame(screen(head, manyRows(1), 0), 80, 20).links());
        }
    }
}

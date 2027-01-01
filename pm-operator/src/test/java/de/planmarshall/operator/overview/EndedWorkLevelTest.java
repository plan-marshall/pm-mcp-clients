/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.overview;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.jline.utils.AttributedString;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.overview.EndedWorkItem;
import de.planmarshall.api.overview.EndedWorkPage;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiLink;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiScreen;
import de.planmarshall.operator.tui.TuiSegment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("EndedWorkLevel")
@EnableGeneratorController
class EndedWorkLevelTest {

    private final Instant baseInstant = Instant.parse("2026-10-20T12:00:00Z");
    private final Clock clock = Clock.fixed(baseInstant, ZoneOffset.UTC);

    @Test
    @DisplayName("empty ended work page returns non-selectable empty row")
    void emptyPage() {
        var page = new EndedWorkPage("proj-a", List.of(), 1, 1, false, false, null);
        var level = new EndedWorkLevel(page);
        var rows = level.rows("en", clock, false, false);

        assertEquals(1, rows.size());
        assertEquals(EndedWorkLevel.EMPTY_ENDED_ROW_ID, rows.getFirst().id());
        assertFalse(rows.getFirst().openable());
        assertTrue(rows.getFirst().line().contains("Nothing in proj-a has ended yet"));
    }

    @Test
    @DisplayName("level metadata contains project breadcrumb")
    void levelMetadata() {
        var page = new EndedWorkPage("proj-a", List.of(), 1, 1, false, false, null);
        var level = new EndedWorkLevel(page).level("en");

        assertEquals(TuiLevel.Kind.ENDED, level.kind());
        assertTrue(level.title().contains("Ended work"));
        assertTrue(level.title().contains("proj-a"));
    }

    @Test
    @DisplayName("ended plan and epic rows render outcomes, PR numbers and timestamps")
    void endedItemsFormatting() {
        var planItem = new EndedWorkItem("pln-1", "plan", "Plan Completed", "merged", null,
                            101, "https://github.com/org/repo/pull/101", "Merged successfully", baseInstant.minusSeconds(3600),
                            null);
        var epicItem = new EndedWorkItem("epc-1", "epic", "Epic Done", null, "completed",
                            null, null, "All plans verified", baseInstant.minusSeconds(7200), null);

        var page = new EndedWorkPage("proj-a", List.of(planItem, epicItem), 1, 2, false, true, null);
        var level = new EndedWorkLevel(page);
        var rows = level.rows("en", clock, false, false);

        // The third row leads to the older page (CR2-052).
        assertEquals(List.of("pln-1", "epc-1", EndedWorkLevel.OLDER_ROW_ID), rows.stream().map(TuiRow::id).toList());

        var planRow = rows.get(0);
        assertEquals("pln-1", planRow.id());
        // The word names the kind; the sign ▸ is a closed branch and ▫ a plan without its word (CR2-394).
        assertTrue(planRow.line().contains("  plan  Plan Completed"), planRow.line());
        assertFalse(planRow.line().contains(Glyphs.COLLAPSED), planRow.line());
        assertFalse(planRow.line().contains(Glyphs.PLAN), planRow.line());
        assertTrue(planRow.line().contains("Plan Completed"));
        assertTrue(planRow.line().contains("merged"));
        assertTrue(planRow.line().contains("#101"));
        assertNotNull(planRow.details());
        assertTrue(planRow.details().contains("Merged successfully"));
        assertFalse(planRow.details().contains("https://"));

        // With help visible: URL revealed
        var helpRows = level.rows("en", clock, true, false);
        assertTrue(helpRows.get(0).details().contains("https://github.com/org/repo/pull/101"));

        var epicRow = rows.get(1);
        assertEquals("epc-1", epicRow.id());
        assertTrue(epicRow.line().contains("◇ epic"));
        assertTrue(epicRow.line().contains("Epic Done"));
        assertTrue(epicRow.line().contains("completed"));
    }

    @Test
    @DisplayName("ended rows draw the outcome in the state cell with its role, the kind and title, and the facts")
    void endedRowsUseTheGrid() {
        var planItem = new EndedWorkItem("pln-1", "plan", "Plan Completed", "merged", null,
                            101, null, "Merged successfully", baseInstant.minusSeconds(3600), null);
        var epicItem = new EndedWorkItem("epc-1", "epic", "Epic Done", null, "completed",
                            null, null, null, baseInstant.minusSeconds(7200), null);
        var level = new EndedWorkLevel(new EndedWorkPage("proj-a", List.of(planItem, epicItem), 1, 1,
                            false, false, null));
        var rows = level.rows("en", clock, false, false);

        for (var columns : new int[]{100, 160}) {
            var plan = rows.get(0).layout();
            var epic = rows.get(1).layout();
            assertNotNull(plan, "the ended plan row carries a layout");
            assertNotNull(epic, "the ended epic row carries a layout");
            var planDrawn = text(plan.compose(columns, true));
            var epicDrawn = text(epic.compose(columns, true));
            assertAll(
                                () -> assertTrue(planDrawn.indexOf("merged") < planDrawn.indexOf("plan  Plan Completed"),
                                                    planDrawn),
                                () -> assertTrue(planDrawn.indexOf("plan  Plan Completed") < planDrawn.indexOf("#101"),
                                                    planDrawn),
                                () -> assertFalse(planDrawn.contains(Glyphs.COLLAPSED) || planDrawn.contains(Glyphs.PLAN),
                                                    "a plan beside its word carries no sign: " + planDrawn),
                                () -> assertEquals(epicDrawn.indexOf("epic  Epic Done"),
                                                    planDrawn.indexOf("plan  Plan Completed"),
                                                    "the blank cell keeps the column of the epic's sign: " + planDrawn),
                                () -> assertEquals(Style.Role.DONE, roleOf(plan.compose(columns, true), "merged")),
                                () -> assertTrue(epicDrawn.indexOf("completed") < epicDrawn.indexOf("\u25c7 epic"),
                                                    epicDrawn),
                                () -> assertEquals(Style.Role.DONE,
                                                    roleOf(epic.compose(columns, true), "completed")));
        }

        var longId = "pln-" + Generators.letterStrings(4, 8).next();
        var longTitle = Generators.letterStrings(70, 90).next();
        var wide = new EndedWorkItem(longId, "plan", longTitle, "merged", null, 101, null, null,
                            baseInstant.minusSeconds(3600), null);
        var wideRow = new EndedWorkLevel(new EndedWorkPage("proj-a", List.of(wide), 1, 1, false,
                            false, null)).rows("en", clock, false, false).getFirst().layout();
        assertNotNull(wideRow);
        var at80Cells = wideRow.compose(80, false);
        var at80 = text(at80Cells);
        assertAll(
                            () -> assertTrue(displayWidth(at80Cells) <= 80,
                                                "the row's cells add up to at most eighty columns: " + at80),
                            () -> assertTrue(at80.startsWith("merged "), at80),
                            () -> assertTrue(at80.contains(longTitle.substring(0, 20)),
                                                "the title is drawn, cut at its end: " + at80),
                            () -> assertTrue(at80.endsWith("\u2026"),
                                                "the title is the cell that carries the ellipsis: " + at80),
                            () -> assertFalse(at80.contains("#101"), "the facts give way before the title: " + at80));
    }

    private static String text(List<TuiSegment> segments) {
        var text = new StringBuilder();
        for (var segment : segments) {
            text.append(segment.text());
        }
        return text.toString();
    }

    private static int displayWidth(List<TuiSegment> segments) {
        int width = 0;
        for (var segment : segments) {
            width += TuiLayout.displayWidth(segment.text());
        }
        return width;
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
    @DisplayName("appendOlderPage advances pagination state and appends deduplicated items")
    void appendOlderPage() {
        var item1 = new EndedWorkItem("pln-1", "plan", "Plan 1", "merged", null, null, null, null,
                            baseInstant.minusSeconds(3600), null);
        var item2 = new EndedWorkItem("pln-2", "plan", "Plan 2", "abandoned", null, null, null, null,
                            baseInstant.minusSeconds(7200), null);

        var page1 = new EndedWorkPage("proj-a", List.of(item1), 1, 2, false, true, null);
        var level = new EndedWorkLevel(page1);

        assertEquals(1, level.currentPage());
        assertTrue(level.hasOlder());
        assertEquals(1, level.items().size());

        var page2 = new EndedWorkPage("proj-a", List.of(item1, item2), 2, 2, true, false, null);
        level.appendOlderPage(page2);

        assertEquals(2, level.currentPage());
        assertFalse(level.hasOlder());
        assertEquals(2, level.items().size());
        assertEquals("pln-2", level.items().get(1).id());
    }

    @Test
    @DisplayName("localizes outcomes in German and sanitizes raw reason tokens")
    void germanOutcomeLocalization() {
        var planItem = new EndedWorkItem("pln-1", "plan", "Plan Clean", "no-change", null,
                            null, null, null, baseInstant.minusSeconds(3600), null);
        var epicItem = new EndedWorkItem("epc-1", "epic", "Epic Cancelled", null, "cancelled",
                            null, null, null, baseInstant.minusSeconds(7200), null);

        var merged = new EndedWorkItem("pln-3", "plan", Generators.letterStrings(60, 80).next(), "merged", null,
                            null, null, null, baseInstant.minusSeconds(10_800), null);

        var page = new EndedWorkPage("proj-a", List.of(planItem, epicItem, merged), 1, 1, false, false, null);
        var level = new EndedWorkLevel(page);
        var rows = level.rows("de", clock, false, false);

        assertEquals(3, rows.size());
        assertTrue(rows.get(2).line().contains("zusammengef\u00fchrt"));
        assertTrue(rows.get(0).line().contains("ohne \u00c4nderung"));
        assertTrue(rows.get(1).line().contains("abgebrochen"));
        for (var row : rows) {
            for (int columns : new int[]{77, 100}) {
                var state = row.layout().compose(columns, true).getFirst().text();
                assertFalse(state.contains("\u2026"), "the German state word fits the column: " + state);
            }
        }
    }

    @Test
    @DisplayName("refreshFirstPage preserves older items while updating page 1")
    void refreshFirstPagePreservesOlder() {
        var item1 = new EndedWorkItem("pln-1", "plan", "Plan 1", "merged", null, null, null, null,
                            baseInstant.minusSeconds(3600), null);
        var item2 = new EndedWorkItem("pln-2", "plan", "Plan 2", "abandoned", null, null, null, null,
                            baseInstant.minusSeconds(7200), null);

        var page1 = new EndedWorkPage("proj-a", List.of(item1), 1, 2, false, true, null);
        var level = new EndedWorkLevel(page1);

        var page2 = new EndedWorkPage("proj-a", List.of(item2), 2, 2, true, false, null);
        level.appendOlderPage(page2);
        assertEquals(2, level.items().size());

        // Refresh with fresh item 0 on page 1
        var item0 = new EndedWorkItem("pln-0", "plan", "Plan Fresh", "merged", null, null, null, null,
                            baseInstant.minusSeconds(60), null);
        var freshPage1 = new EndedWorkPage("proj-a", List.of(item0, item1), 1, 2, false, true, null);
        level.refreshFirstPage(freshPage1);

        assertEquals(3, level.items().size());
        assertEquals("pln-0", level.items().get(0).id());
        assertEquals("pln-1", level.items().get(1).id());
        assertEquals("pln-2", level.items().get(2).id());
    }

    @Test
    @DisplayName("an outcome that is longer in the ASCII table is drawn whole (CR2-053)")
    void outcomeIsWholeInAscii() {
        var item = new EndedWorkItem("pln-1", "plan", Generators.letterStrings(5, 9).next(), "returned", null, null, null,
                            null, baseInstant.minusSeconds(3600), null);
        var level = new EndedWorkLevel(new EndedWorkPage("proj-a", List.of(item), 1, 1, false, false, null));

        var screen = new TuiScreen("Ended", TuiLevel.Kind.ENDED, level.rows("de", clock, false, true), 0, "", false, true, 0);
        var drawn = String.join("\n", new TuiLayout("de", true).render(screen, 120, 24).stream()
                            .map(AttributedString::toString).toList());

        assertTrue(drawn.contains("zurueckgegeben "), drawn);
    }

    @ParameterizedTest(name = "{0} columns")
    @ValueSource(ints = {60, 80, 99, 120})
    @DisplayName("why a plan was stopped stands below its row at every width (CR2-054)")
    void reasonStandsAtEveryWidth(int columns) {
        var reason = Generators.letterStrings(10, 30).next();
        var item = new EndedWorkItem("pln-1", "plan", Generators.letterStrings(5, 9).next(), "aborted", null, null, null,
                            reason, baseInstant.minusSeconds(3600), null);
        var level = new EndedWorkLevel(new EndedWorkPage("proj-a", List.of(item), 1, 1, false, false, null));

        var screen = new TuiScreen("Ended", TuiLevel.Kind.ENDED, level.rows("en", clock, false, false), 0, "", false, true, 0);
        var drawn = new TuiLayout("en", false).render(screen, columns, 24).stream().map(AttributedString::toString).toList();

        assertTrue(drawn.stream().anyMatch(line -> line.strip().equals(reason)), String.join("\n", drawn));
    }

    @Test
    @DisplayName("the number of a pull request is a link where its address is a web address (CR2-043)")
    void pullRequestIsALink() {
        int number = Generators.integers(1, 999).next();
        var url = "https://example.org/" + Generators.letterStrings(3, 8).next() + "/pull/" + number;
        var web = new EndedWorkItem("pln-1", "plan", "Alpha", "merged", null, number, url, null, baseInstant, null);
        var other = new EndedWorkItem("pln-2", "plan", "Beta", "merged", null, number, "file:///etc/hosts", null, baseInstant, null);
        var none = new EndedWorkItem("pln-3", "plan", "Gamma", "merged", null, null, null, null, baseInstant, null);

        var rows = new EndedWorkLevel(new EndedWorkPage("proj-a", List.of(web, other, none), 1, 1, false, false, null))
                            .rows("en", clock, false, false);

        assertAll(
                            () -> assertEquals(new TuiLink("#" + number, url), rows.get(0).link()),
                            () -> assertNull(rows.get(1).link()),
                            () -> assertNull(rows.get(2).link()));
    }
}

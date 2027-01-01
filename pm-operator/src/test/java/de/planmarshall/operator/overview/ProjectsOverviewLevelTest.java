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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.EndedWorkItem;
import de.planmarshall.api.overview.EndedWorkPage;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.operator.LoadRefusal;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiScreen;
import de.planmarshall.operator.tui.TuiSegment;
import de.planmarshall.operator.tui.TuiViewStack;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("ProjectsOverviewLevel")
class ProjectsOverviewLevelTest {

    /** A folded group's row: the selection cell, its number, its name and, right-aligned, its count. */
    private static final Pattern GROUP_LINE = Pattern.compile("^.\\s+[1-3] \\p{L}+\\s+(\\d+) ");

    private final Instant baseInstant = Instant.parse("2026-10-20T12:00:00Z");
    private final Clock clock = Clock.fixed(baseInstant, ZoneOffset.UTC);

    @Test
    @DisplayName("empty overview produces the two non-selectable message rows naming project add without projects (CR2-075, CR2-082)")
    void emptyProjects() {
        var level = new ProjectsOverviewLevel(List.of());
        var rows = level.rows("en", clock);

        assertEquals(2, rows.size(), rows.toString());
        var row = rows.getFirst();
        assertEquals(ProjectsOverviewLevel.EMPTY_ROW_ID, row.id());
        assertFalse(row.openable());
        assertFalse(row.needsOperator());
        assertTrue(row.line().contains("Nothing needs you and nothing runs"), row.line());
        assertTrue(row.line().contains("No project is enrolled"), row.line());
        assertTrue(rows.get(1).line().contains("project add <path>"), rows.get(1).line());
    }

    @Test
    @DisplayName("level metadata contains the agreed overview title")
    void levelMetadata() {
        var enLevel = ProjectsOverviewLevel.level("en");
        assertEquals(TuiLevel.Kind.OVERVIEW, enLevel.kind());
        assertEquals("What needs you \u00b7 what runs", enLevel.title());

        var deLevel = ProjectsOverviewLevel.level("de");
        assertEquals("Was dich braucht \u00b7 was l\u00e4uft", deLevel.title());
    }

    @Test
    @DisplayName("every kind of NeedsOperatorKind belongs to exactly one group by its constant")
    void everyKindIsGrouped() {
        for (var kind : NeedsOperatorKind.values()) {
            assertNotNull(ProjectsOverviewLevel.groupOf(kind), "no group for " + kind);
        }
        for (var kind : List.of(NeedsOperatorKind.DECISION, NeedsOperatorKind.WAIVER)) {
            assertEquals(OverviewGroup.DECIDE, ProjectsOverviewLevel.groupOf(kind), kind.name());
        }
        for (var kind : List.of(NeedsOperatorKind.FINDINGS, NeedsOperatorKind.LANDING_FAILED)) {
            assertEquals(OverviewGroup.REVIEW, ProjectsOverviewLevel.groupOf(kind), kind.name());
        }
        for (var kind : List.of(NeedsOperatorKind.HELD, NeedsOperatorKind.CONDITION,
                            NeedsOperatorKind.STALLED, NeedsOperatorKind.INTEGRITY_HOLD,
                            NeedsOperatorKind.WAITS_FOR_YOU, NeedsOperatorKind.OTHER)) {
            assertEquals(OverviewGroup.UNBLOCK, ProjectsOverviewLevel.groupOf(kind), kind.name());
        }
        for (var kind : List.of(NeedsOperatorKind.SETUP, NeedsOperatorKind.CREDENTIAL,
                            NeedsOperatorKind.CLEANUP_DUE)) {
            assertEquals(OverviewGroup.MACHINE, ProjectsOverviewLevel.groupOf(kind), kind.name());
        }
    }

    @Test
    @DisplayName("two items of one kind and one link that belong to different work get distinct row ids")
    void itemsOfOneKindAndLinkGetDistinctRowIds() {
        var link = "/api/v1/plans/shared";
        var since = baseInstant.minusSeconds(60);
        var first = new NeedsOperatorItem(NeedsOperatorKind.CONDITION, link, null, null,
                            new WorkLocation("plan-1", "Plan One", null), since, "plan");
        var second = new NeedsOperatorItem(NeedsOperatorKind.CONDITION, link, null, null,
                            new WorkLocation("plan-2", "Plan Two", null), since, "plan");
        var level = new ProjectsOverviewLevel(List.of(),
                            new NeedsOperatorPage(1, 1, false, false, 2, List.of(first, second)));

        var firstId = ProjectsOverviewLevel.rowIdOf(first);
        var secondId = ProjectsOverviewLevel.rowIdOf(second);

        assertNotEquals(firstId, secondId, "two rows must never share an id");
        assertEquals(first, level.needsItemOf(firstId));
        assertEquals(second, level.needsItemOf(secondId));
    }

    @Test
    @DisplayName("the root shows the four bands, the folded groups below 120 columns and their heading counts")
    void fourBandsBelow120() {
        var item = decisionItem("Q-001", "Plan One", 60);
        var level = level(needsPage(item), List.of(detail("proj-a", List.of(
                                                plan("plan-run", "Fix Relay", "execute", "running", 2, 3, null),
                                                plan("plan-wait", "Relay metrics", "execute", "paused", 0, 0, "paused")))),
                            List.of(ended("proj-a", List.of(endedItem("plan-ship", "Relay ships", "merged", 1800, 211),
                                                endedItem("plan-fail", "Relay fails", "aborted", 3600, null)))));

        var rows = level.rows("en", clock, 80, 24, Set.of());
        var lines = lines(rows);

        assertAll(
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("! Needs you")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Runs now")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains(Glyphs.PAUSED + " Waits")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("\u2713 Ended today")), lines.toString()),
                            () -> assertTrue(rows.stream().anyMatch(row -> row.line().contains("Decide")
                                                && row.line().contains("Plan One")), rows.toString()),
                            () -> assertFalse(rows.stream().anyMatch(row -> row.id().equals(ProjectsOverviewLevel.rowIdOf(item))),
                                                "below 120 a folded group shows no item row: " + rows),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Fix Relay")
                                                && line.contains("execute 2/3")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Relay metrics")
                                                && line.contains("paused at execute")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Relay ships")
                                                && line.contains("shipped 11:30 #211")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Relay fails")
                                                && line.contains("failed 11:00")), lines.toString())
        );
    }

    @Test
    @DisplayName("CR2-334: with LANG=C the German group rows keep one column grid, measured as they are written")
    void germanGroupRowsKeepTheirColumnsInPlainSigns() {
        var decision = decisionItem("Q-001", "Plan Eins", 60);
        var findings = new NeedsOperatorItem(NeedsOperatorKind.FINDINGS, null, null, null,
                            new WorkLocation("plan-zwei", "Plan Zwei", null), baseInstant.minusSeconds(120), "plan");
        var held = conditionItem("plan-drei", "Plan Drei", 180);
        var level = level(needsPage(decision, findings, held), List.of(), List.of());
        var rows = level.rows("de", clock, 80, 24, Set.of());
        var screen = new TuiScreen("plan-marshall", TuiLevel.Kind.OVERVIEW, rows, 0, "", false, true, 0);

        var utf8 = groupLines(new TuiLayout("de", false), screen);
        var plain = groupLines(new TuiLayout("de", true), screen);

        assertAll(
                            () -> assertEquals(3, utf8.size(), utf8.toString()),
                            () -> assertEquals(3, plain.size(), plain.toString()),
                            () -> assertTrue(plain.get(1).contains("Pruefen"), plain.toString()),
                            () -> assertTrue(plain.get(2).contains("Loesen"), plain.toString()),
                            () -> assertEquals(1, utf8.stream().map(ProjectsOverviewLevelTest::countColumn).distinct().count(),
                                                utf8.toString()),
                            () -> assertEquals(1, plain.stream().map(ProjectsOverviewLevelTest::countColumn).distinct().count(),
                                                "the count stands in one column: " + plain),
                            () -> assertEquals(1, plain.stream().map(line -> line.stripTrailing().length()).distinct().count(),
                                                "the age ends in one column: " + plain));
    }

    /** The drawn lines of the folded groups: a number, the group's name, its count. */
    private static List<String> groupLines(TuiLayout layout, TuiScreen screen) {
        return layout.render(screen, 80, 24).stream().map(Object::toString)
                            .filter(line -> GROUP_LINE.matcher(line).find()).toList();
    }

    private static int countColumn(String line) {
        var matcher = GROUP_LINE.matcher(line);
        assertTrue(matcher.find(), line);
        return matcher.end(1);
    }

    @Test
    @DisplayName("an unfolded group shows its need rows in place, with the command whole")
    void unfoldedGroupShowsRowsInPlace() {
        var item = decisionItem("Q-001", "Plan One", 60);
        var level = level(needsPage(item), List.of(), List.of());
        var rows = level.rows("en", clock, 80, 24, Set.of(OverviewGroup.DECIDE));
        var needRow = rows.stream().filter(row -> row.id().equals(ProjectsOverviewLevel.rowIdOf(item)))
                            .findFirst().orElseThrow();
        var drawn = compose(needRow, 80 - 2);
        assertAll(
                            () -> assertTrue(rowIndex(rows, ProjectsOverviewLevel.groupRowId(OverviewGroup.DECIDE))
                                                < rowIndex(rows, ProjectsOverviewLevel.rowIdOf(item))),
                            () -> assertTrue(drawn.contains("Decide"), drawn),
                            () -> assertTrue(drawn.contains("Q-001"), "decision id shown: " + drawn),
                            () -> assertTrue(drawn.contains("Plan One"), drawn),
                            () -> assertTrue(drawn.contains("answer Q-001"), drawn),
                            () -> assertTrue(TuiLayout.displayWidth(drawn) <= 80 - 2, drawn)
        );
    }

    @Test
    @DisplayName("a row prints the full address of a decision whose id another row has too")
    void sharedDecisionIdsInFull() {
        var one = Generators.letterStrings(4, 8).next();
        var other = one + "-" + Generators.letterStrings(4, 8).next();
        var first = Generators.letterStrings(2, 4).next();
        var second = Generators.letterStrings(2, 4).next();
        var link = "/decisions/" + first + "%20" + second;
        var level = level(needsPage(
                            new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/" + one + link, null, null, null,
                                                clock.instant(), "plan"),
                            new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/" + other + link, null, null, null,
                                                clock.instant(), "plan")),
                            List.of(), List.of());

        var drawn = level.rows("en", clock, 120, 40, Set.of()).stream()
                            .filter(row -> row.id().startsWith(ProjectsOverviewLevel.NEEDS_ITEM_PREFIX))
                            .map(row -> compose(row, 120 - 2)).toList();

        assertAll(
                            () -> assertTrue(drawn.getFirst().contains("answer \"" + one + "/" + first + " " + second + "\""),
                                                drawn.toString()),
                            () -> assertTrue(drawn.getLast().contains("answer \"" + other + "/" + first + " " + second + "\""),
                                                drawn.toString()),
                            () -> assertFalse(drawn.toString().contains("%20"), "the id is shown as it is: " + drawn));
    }

    @Test
    @DisplayName("from 120 columns all needs are rows under a sub-heading per group, the first nine numbered")
    void allNeedsAsNumberedRowsFrom120() {
        var items = new ArrayList<NeedsOperatorItem>();
        for (int index = 1; index <= 11; index++) {
            items.add(decisionItem("Q-" + String.format("%03d", index), "Plan " + index, 60 + index));
        }
        var level = level(needsPage(items.toArray(NeedsOperatorItem[]::new)), List.of(), List.of());
        var rows = level.rows("en", clock, 120, 40, Set.of());
        var needRows = rows.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.NEEDS_ITEM_PREFIX)).toList();
        var lines = lines(rows);

        assertAll(
                            () -> assertTrue(lines.contains("Decide \u00b7 11"), lines.toString()),
                            () -> assertEquals(11, needRows.size(), rows.toString()),
                            () -> assertTrue(compose(needRows.getFirst(), 120 - 2).stripLeading().startsWith("1 "),
                                                compose(needRows.getFirst(), 120 - 2)),
                            () -> assertTrue(compose(needRows.get(8), 120 - 2).stripLeading().startsWith("9 "),
                                                compose(needRows.get(8), 120 - 2)),
                            () -> assertFalse(compose(needRows.get(9), 120 - 2).stripLeading().startsWith("10"),
                                                "the tenth need is unnumbered: " + compose(needRows.get(9), 120 - 2)),
                            () -> assertTrue(compose(needRows.getFirst(), 120 - 2).contains("answer Q-001"),
                                                compose(needRows.getFirst(), 120 - 2)),
                            () -> assertTrue(compose(needRows.getFirst(), 120 - 2).contains("Q-001"),
                                                compose(needRows.getFirst(), 120 - 2))
        );
    }

    @Test
    @DisplayName("at 80 columns the longest German act and a long plan id keep the command whole and the title minimum")
    void commandWholeAt80Columns() {
        var longPlanId = "plan-sehr-langes-kennzeichen-1234567890";
        var subject = "Ein langer Betreff der nicht verschwinden darf";
        var item = new NeedsOperatorItem(NeedsOperatorKind.CONDITION, null, null, null,
                            new WorkLocation(longPlanId, subject, null), baseInstant.minusSeconds(120), "plan");
        var level = level(needsPage(item), List.of(), List.of());
        var rows = level.rows("de", clock, 80, 24, Set.of(OverviewGroup.UNBLOCK));
        var row = rows.stream().filter(candidate -> candidate.id().equals(ProjectsOverviewLevel.rowIdOf(item)))
                            .findFirst().orElseThrow();
        var layout = assertNotNullAndGet(row.layout());
        var drawn = layout.compose(80 - 3, false).stream().map(TuiSegment::text)
                            .collect(Collectors.joining()).stripTrailing();

        assertAll(
                            () -> assertTrue(drawn.contains("Korrigieren"), drawn),
                            () -> assertTrue(drawn.contains("plan " + longPlanId), "the command stays whole: " + drawn),
                            () -> assertTrue(drawn.contains(subject.substring(0, RowLayout.COMPACT_TITLE_MIN_COLUMNS - 3)),
                                                "the title keeps at least its minimum width: " + drawn),
                            () -> assertTrue(TuiLayout.displayWidth(drawn) <= 80 - 3, drawn)
        );
    }

    @Test
    @DisplayName("a band longer than its budget keeps its heading, at least three rows and one N more row")
    void bandBudgetAndOverflow() {
        var plans = new ArrayList<ActivePlanSummary>();
        for (int index = 1; index <= 60; index++) {
            plans.add(plan("plan-" + index, "Running plan " + index, "execute", "running", 1, 2, null));
        }
        var level = level(needsPage(decisionItem("Q-1", "Plan One", 60)),
                            List.of(detail("proj-a", plans)),
                            List.of(ended("proj-a", List.of(endedItem("plan-ship", "Ships", "merged", 600, 7)))));

        for (var size : List.of(new int[]{80, 24}, new int[]{120, 40}, new int[]{200, 50})) {
            var rows = level.rows("en", clock, size[0], size[1], Set.of());
            var lines = lines(rows);
            var headingIndex = rowIndex(rows, ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_RUNS));
            var nextBand = nextBandIndex(rows, headingIndex);
            var runSlice = rows.subList(headingIndex, nextBand);
            var itemRows = runSlice.stream().filter(row -> row.id().startsWith("plan-")).toList();
            var moreRows = runSlice.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.MORE_PREFIX)).toList();

            assertAll(
                                () -> assertTrue(runSlice.getFirst().line().contains("Runs now")
                                                    && runSlice.getFirst().line().contains("60"),
                                                    "heading and count stay: " + runSlice),
                                () -> assertTrue(itemRows.size() >= 3, "at least three rows: " + runSlice),
                                () -> assertEquals(1, moreRows.size(), "one N more row: " + runSlice),
                                () -> assertTrue(moreRows.getFirst().line().chars().anyMatch(Character::isDigit)
                                                    && moreRows.getFirst().line().contains(" more"),
                                                    moreRows.getFirst().line()),
                                () -> assertTrue(lines.size() <= size[1] - 4,
                                                    "body fits " + size[0] + "x" + size[1] + ": " + rows.size()),
                                () -> assertTrue(lines.stream().anyMatch(line -> line.contains("! Needs you")), lines.toString()),
                                () -> assertTrue(lines.stream().anyMatch(line -> line.contains("\u2713 Ended today")), lines.toString())
            );
        }
    }

    @Test
    @DisplayName("when four bands plus the folded needs do not fit the needs fold and the bands keep three rows")
    void compactRowBudgetAtTheLeastHeight() {
        var plans = new ArrayList<ActivePlanSummary>();
        var endedItems = new ArrayList<EndedWorkItem>();
        for (int index = 1; index <= 5; index++) {
            plans.add(plan("plan-" + index, "Running plan " + index, "execute", "running", 1, 2, null));
            plans.add(plan("paused-" + index, "Paused plan " + index, "execute", "paused", 1, 2, null));
            endedItems.add(endedItem("ended-" + index, "Ended plan " + index, "merged", 60 + index, index));
        }
        var items = List.of(decisionItem("Q-1", "One", 10), conditionItem("plan-c", "Two", 20),
                            setupItem("proj-a", "Three", 30), cleanupItem(40));
        var level = level(needsPage(items.toArray(NeedsOperatorItem[]::new)),
                            List.of(detail("proj-a", plans)),
                            List.of(ended("proj-a", endedItems)));

        var rows = level.rows("en", clock, 80, 20, Set.of());
        var lines = lines(rows);

        assertAll(
                            () -> assertTrue(lines.size() <= 20 - 4, "fits the 20-row terminal: " + rows.size()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("! Needs you")
                                                && line.contains("4")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("\u25b6 Runs now")
                                                && line.contains("5")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("\u2713 Ended today")), lines.toString())
        );
        for (var band : List.of(ProjectsOverviewLevel.BAND_NEEDS, ProjectsOverviewLevel.BAND_RUNS,
                            ProjectsOverviewLevel.BAND_ENDED)) {
            assertTrue(rows.stream().anyMatch(row -> row.id().equals(ProjectsOverviewLevel.bandRowId(band))),
                                "band heading visible: " + band + " in " + rows);
        }
        var needsAt = rowIndex(rows, ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_NEEDS));
        var runsAt = rowIndex(rows, ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_RUNS));
        var waitsAt = rowIndex(rows, ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_WAITS));
        assertAll(
                            () -> assertEquals(1, runsAt - needsAt,
                                                "the needs band folded to its heading: " + rows),
                            () -> assertEquals(5, waitsAt - runsAt,
                                                "the runs band keeps a heading, three rows and one more row: " + rows),
                            () -> assertTrue(rows.subList(runsAt, waitsAt).stream()
                                                .filter(row -> row.id().startsWith("plan-")).count() >= 3, rows.toString())
        );
    }

    @Test
    @DisplayName("at 80x24 four full bands fit and every group of what needs you stays named (CR2-061)")
    void bandBudgetReducesBeforeFoldingNeeds() {
        var plans = new ArrayList<ActivePlanSummary>();
        var endedItems = new ArrayList<EndedWorkItem>();
        for (int index = 1; index <= 5; index++) {
            plans.add(plan("plan-" + index, "Running plan " + index, "execute", "running", 1, 2, null));
            plans.add(plan("paused-" + index, "Paused plan " + index, "execute", "paused", 1, 2, null));
            endedItems.add(endedItem("ended-" + index, "Ended plan " + index, "merged", 60 + index, index));
        }
        var findings = new NeedsOperatorItem(NeedsOperatorKind.FINDINGS, null, null,
                            new WorkLocation("epic-1", "Epic One", null), null,
                            baseInstant.minusSeconds(15), "epic");
        var items = List.of(decisionItem("Q-1", "One", 10), findings, conditionItem("plan-c", "Two", 20),
                            setupItem("proj-a", "Three", 30));
        var level = level(needsPage(items.toArray(NeedsOperatorItem[]::new)),
                            List.of(detail("proj-a", plans)), List.of(ended("proj-a", endedItems)));

        var rows = level.rows("en", clock, 80, 24, Set.of());
        var needsAt = rowIndex(rows, ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_NEEDS));
        var runsAt = rowIndex(rows, ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_RUNS));
        var needsSlice = rows.subList(needsAt, runsAt);

        assertAll(
                            () -> assertTrue(rows.size() <= 20, rows.toString()),
                            () -> assertEquals(4, needsSlice.stream().filter(row -> row.id()
                                                .startsWith(ProjectsOverviewLevel.GROUP_PREFIX)).count(), needsSlice.toString()),
                            () -> assertTrue(needsSlice.stream().noneMatch(row -> row.id()
                                                .startsWith(ProjectsOverviewLevel.MORE_PREFIX)), needsSlice.toString())
        );
    }

    @Test
    @DisplayName("a runtime that answers neither read is said once, with the command that starts it (CR2-042)")
    void unreachableRuntimeIsSaidOnce() {
        var level = new ProjectsOverviewLevel(List.of(), null, LoadRefusal.unreachable("en", "projects"),
                            LoadRefusal.unreachable("en", "needs"), List.of(), List.of());

        var texts = level.rows("en", clock, 80, 24, Set.of()).stream()
                            .map(row -> row.segments().stream().map(TuiSegment::text).reduce("", String::concat)).toList();

        assertAll(
                            () -> assertEquals(1, texts.stream().filter(text -> text.contains("The runtime does not answer"))
                                                .count(), texts.toString()),
                            () -> assertEquals(1, texts.stream().filter(text -> text.contains("pm-operator runtime start"))
                                                .count(), texts.toString()),
                            () -> assertTrue(texts.stream().noneMatch(text -> text.contains("refused")
                                                || text.contains("Update the client")), texts.toString())
        );
    }

    @Test
    @DisplayName("refusal rows are deducted from the body height the bands may use")
    void refusalRowsReduceBandBudget() {
        var plans = new ArrayList<ActivePlanSummary>();
        var endedItems = new ArrayList<EndedWorkItem>();
        for (int index = 1; index <= 5; index++) {
            plans.add(plan("plan-" + index, "Running plan " + index, "execute", "running", 1, 2, null));
            plans.add(plan("paused-" + index, "Paused plan " + index, "execute", "paused", 1, 2, null));
            endedItems.add(endedItem("ended-" + index, "Ended plan " + index, "merged", 60 + index, index));
        }
        var level = new ProjectsOverviewLevel(List.of(), null, null,
                            LoadRefusal.unreachable("en", "needs"), List.of(detail("proj-a", plans)),
                            List.of(ended("proj-a", endedItems)));

        var rows = level.rows("en", clock, 80, 20, Set.of());

        assertAll(
                            () -> assertTrue(rows.size() <= 16, rows.toString()),
                            () -> assertTrue(rows.stream().anyMatch(row -> row.id().equals(
                                                ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_RUNS))), rows.toString()),
                            () -> assertTrue(rows.stream().anyMatch(row -> row.id().equals(
                                                ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_WAITS))), rows.toString()),
                            () -> assertTrue(rows.stream().anyMatch(row -> row.id().equals(
                                                ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_ENDED))), rows.toString())
        );
    }

    @Test
    @DisplayName("at 120 columns the more row counts only hidden needs, never group subheadings")
    void hiddenNeedsCountExcludesSubheadings() {
        var plans = new ArrayList<ActivePlanSummary>();
        var endedItems = new ArrayList<EndedWorkItem>();
        for (int index = 1; index <= 5; index++) {
            plans.add(plan("plan-" + index, "Running plan " + index, "execute", "running", 1, 2, null));
            plans.add(plan("paused-" + index, "Paused plan " + index, "execute", "paused", 1, 2, null));
            endedItems.add(endedItem("ended-" + index, "Ended plan " + index, "merged", 60 + index, index));
        }
        var items = new NeedsOperatorItem[]{
                            decisionItem("Q-1", "Plan One", 10),
                            new NeedsOperatorItem(NeedsOperatorKind.FINDINGS, null, null,
                                                new WorkLocation("epic-1", "Epic One", null), null,
                                                baseInstant.minusSeconds(20), "epic"),
                            conditionItem("plan-c", "Two", 30),
                            cleanupItem(40)
        };
        var level = level(needsPage(items), List.of(detail("proj-a", plans)),
                            List.of(ended("proj-a", endedItems)));

        var rows = level.rows("en", clock, 120, 24, Set.of());
        var needsAt = rowIndex(rows, ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_NEEDS));
        var runsAt = rowIndex(rows, ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_RUNS));
        var needsSlice = rows.subList(needsAt, runsAt);
        var more = needsSlice.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.MORE_PREFIX))
                            .findFirst().orElseThrow(() -> new AssertionError("no more row: " + needsSlice));

        assertAll(
                            () -> assertTrue(more.line().contains("3 more"), more.line()),
                            () -> assertFalse(more.line().contains("5 more"), more.line()),
                            () -> assertTrue(needsSlice.stream().anyMatch(row -> row.id().startsWith(ProjectsOverviewLevel.SUBHEAD_PREFIX)))
        );
    }

    @Test
    @DisplayName("band heading ids and numbered lookup helpers follow the stable order")
    void bandHeadingIdsAndNumberedLookups() {
        var items = new NeedsOperatorItem[]{
                            decisionItem("Q-1", "Plan One", 10),
                            conditionItem("plan-c", "Two", 20),
                            cleanupItem(30)
        };
        var level = level(needsPage(items), List.of(), List.of());

        assertAll(
                            () -> assertEquals(ProjectsOverviewLevel.BAND_NEEDS,
                                                ProjectsOverviewLevel.bandOfRowId(ProjectsOverviewLevel.bandRowId(
                                                                    ProjectsOverviewLevel.BAND_NEEDS))),
                            () -> assertNull(ProjectsOverviewLevel.bandOfRowId(ProjectsOverviewLevel.rowIdOf(items[0]))),
                            () -> assertNull(ProjectsOverviewLevel.bandOfRowId(null)),
                            () -> assertEquals(items[0], level.needsItemByNumber(1)),
                            () -> assertEquals(items[1], level.needsItemByNumber(2)),
                            () -> assertEquals(items[2], level.needsItemByNumber(3)),
                            () -> assertNull(level.needsItemByNumber(0)),
                            () -> assertNull(level.needsItemByNumber(4)),
                            () -> assertEquals(OverviewGroup.DECIDE, level.groupAtNumber(1)),
                            () -> assertEquals(OverviewGroup.UNBLOCK, level.groupAtNumber(2)),
                            () -> assertEquals(OverviewGroup.MACHINE, level.groupAtNumber(3)),
                            () -> assertNull(level.groupAtNumber(4))
        );
    }

    @Test
    @DisplayName("the paused glyph is the single-cell double bar, not the ambiguous pause sign")
    void pausedGlyphIsDoubleBar() {
        assertAll(
                            () -> assertEquals("\u2016", OverviewFormatting.stateGlyph("paused")),
                            () -> assertEquals("\u2016", OverviewFormatting.stateGlyph("pausing")),
                            () -> assertEquals("\u2016", OverviewFormatting.stateGlyph("held")),
                            () -> assertFalse(Glyphs.utf8Table().contains("\u23f8"), "the pause sign is gone from the table"),
                            () -> assertEquals(1, TuiLayout.displayWidth(OverviewFormatting.stateGlyph("paused")))
        );
    }

    @Test
    @DisplayName("the four-argument constructor keeps the details and ended pages without refusals")
    void convenienceConstructorWithoutRefusals() {
        var item = decisionItem("Q-1", "Plan One", 60);
        var level = new ProjectsOverviewLevel(List.of(), needsPage(item),
                            List.of(detail("proj-a", List.of(
                                                plan("plan-run", "Fix Relay", "execute", "running", 1, 2, null)))),
                            List.of(ended("proj-a", List.of(endedItem("plan-ship", "Relay ships", "merged", 60, 7)))));
        var lines = lines(level.rows("en", clock, 120, 40, Set.of()));

        assertAll(
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Fix Relay")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Relay ships")),
                                                lines.toString())
        );
    }

    @Test
    @DisplayName("each band exposes its rows on its own list level and an unknown band is empty")
    void bandRowsCoverEveryBand() {
        var item = decisionItem("Q-1", "Plan One", 60);
        var level = level(needsPage(item), List.of(detail("proj-a", List.of(
                                                plan("plan-run", "Fix Relay", "execute", "running", 1, 2, null),
                                                plan("plan-pause", "Relay metrics", "execute", "paused", 0, 0, "paused")))),
                            List.of(ended("proj-a", List.of(endedItem("plan-ship", "Relay ships", "merged", 60, 7)))));
        var noNeeds = new ProjectsOverviewLevel(List.of());

        assertAll(
                            () -> assertTrue(level.bandRows(ProjectsOverviewLevel.BAND_NEEDS, "en", clock)
                                                .stream().anyMatch(row -> row.line().contains("Plan One"))),
                            () -> assertFalse(level.bandRows(ProjectsOverviewLevel.BAND_RUNS, "en", clock)
                                                .isEmpty()),
                            () -> assertFalse(level.bandRows(ProjectsOverviewLevel.BAND_WAITS, "en", clock)
                                                .isEmpty()),
                            () -> assertFalse(level.bandRows(ProjectsOverviewLevel.BAND_ENDED, "en", clock)
                                                .isEmpty()),
                            () -> assertTrue(level.bandRows("unknown", "en", clock).isEmpty()),
                            () -> assertTrue(noNeeds.bandRows(ProjectsOverviewLevel.BAND_NEEDS, "en", clock)
                                                .isEmpty())
        );
    }

    @Test
    @DisplayName("oldestItem returns the oldest need of a group and null for missing needs or an empty group")
    void oldestItemCoversMissingAndEmptyGroups() {
        var older = decisionItem("Q-old", "Older", 120);
        var newer = decisionItem("Q-new", "Newer", 60);
        var level = level(needsPage(newer, older), List.of(), List.of());

        assertAll(
                            () -> assertEquals(older, level.oldestItem(OverviewGroup.DECIDE)),
                            () -> assertNull(level.oldestItem(OverviewGroup.REVIEW)),
                            () -> assertNull(new ProjectsOverviewLevel(List.of()).oldestItem(OverviewGroup.DECIDE)),
                            () -> assertNull(ProjectsOverviewLevel.groupOfRowId("group:missing")),
                            () -> assertNull(ProjectsOverviewLevel.groupOfRowId(null))
        );
    }

    @Test
    @DisplayName("paused reasons cover a known kind, an unknown wire kind and the default paused reason")
    void pausedReasonCoversKnownUnknownAndDefault() {
        var known = plan("plan-known", "Known focus", "execute", "paused", 0, 0, "decision");
        var unknown = plan("plan-unknown", "Unknown focus", "execute", "paused", 0, 0, "mystery");
        var neutral = plan("plan-neutral", "Neutral focus", "execute", "paused", 0, 0, "paused");
        var level = level(needsPage(decisionItem("Q-1", "Plan One", 60)),
                            List.of(detail("proj-a", List.of(known, unknown, neutral))),
                            List.of(ended("proj-a", List.of(endedItem("plan-null", "Null outcome", null, 60, 7)))));
        var lines = lines(level.rows("en", clock, 120, 40, Set.of()));

        assertAll(
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Known focus")),
                                                lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Unknown focus")
                                                && line.contains("mystery")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Neutral focus")),
                                                lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(line -> line.contains("Null outcome")
                                                && line.contains("failed")), lines.toString())
        );
    }

    @Test
    @DisplayName("at the least height the compact bands keep every heading and trim overflowing rows")
    void compactLayoutAtTheLeastHeight() {
        var plans = new ArrayList<ActivePlanSummary>();
        for (int index = 1; index <= 20; index++) {
            plans.add(plan("plan-" + index, "Running plan " + index, "execute", "running", 1, 2, null));
        }
        var items = List.of(decisionItem("Q-1", "One", 10), conditionItem("plan-c", "Two", 20),
                            setupItem("proj-a", "Three", 30), cleanupItem(40));
        var level = level(needsPage(items.toArray(NeedsOperatorItem[]::new)),
                            List.of(detail("proj-a", plans)),
                            List.of(ended("proj-a", List.of(endedItem("plan-ship", "Ships", "merged", 600, 7)))));
        var rows = level.rows("en", clock, 80, 8, Set.of());

        assertAll(
                            () -> assertTrue(rows.size() <= 4, "body fits 8 rows: " + rows),
                            () -> assertTrue(rows.stream().anyMatch(row -> row.id()
                                                .equals(ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_NEEDS)))),
                            () -> assertTrue(rows.stream().anyMatch(row -> row.id()
                                                .equals(ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_RUNS)))),
                            () -> assertTrue(rows.stream().anyMatch(row -> row.id()
                                                .equals(ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_ENDED))))
        );
    }

    @Test
    @DisplayName("a wide short body lowers its row budget until two overflowing bands fit")
    void wideShortTerminalLowersTheBudget() {
        var plans = new ArrayList<ActivePlanSummary>();
        var endedItems = new ArrayList<EndedWorkItem>();
        for (int index = 1; index <= 20; index++) {
            plans.add(plan("plan-" + index, "Running plan " + index, "execute", "running", 1, 2, null));
            endedItems.add(endedItem("ended-" + index, "Ended plan " + index, "merged", 60 + index, index));
        }
        var level = new ProjectsOverviewLevel(List.of(), null,
                            List.of(detail("proj-a", plans)),
                            List.of(ended("proj-a", endedItems)));

        var tight = level.rows("en", clock, 120, 20, Set.of());
        var extreme = level.rows("en", clock, 120, 8, Set.of());

        assertAll(
                            () -> assertTrue(tight.size() <= 16, "body fits 20 rows: " + tight),
                            () -> assertTrue(tight.stream().anyMatch(row -> row.id()
                                                .equals(ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_RUNS)))),
                            () -> assertTrue(tight.stream().anyMatch(row -> row.id()
                                                .equals(ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_ENDED)))),
                            () -> assertTrue(tight.stream().anyMatch(row -> row.line().contains("Running plan 1")),
                                                "the 20-row body keeps at least one running plan: " + tight),
                            () -> assertTrue(tight.stream().anyMatch(row -> row.line().contains("Ended plan 1")),
                                                "the 20-row body keeps at least one ended work item: " + tight),
                            () -> assertTrue(extreme.stream().anyMatch(row -> row.id()
                                                .equals(ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_RUNS)))),
                            () -> assertTrue(extreme.stream().anyMatch(row -> row.id()
                                                .equals(ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_ENDED))))
        );
    }

    @Test
    @DisplayName("groups shown folded hide nothing, so no N more row stands below them (CR2-065)")
    void foldedGroupsHideNothing() {
        var items = new ArrayList<NeedsOperatorItem>();
        for (int index = 1; index <= 20; index++) {
            items.add(decisionItem("Q-" + index, Generators.letterStrings(5, 12).next(), 60 + index));
        }
        var rows = level(needsPage(items.toArray(NeedsOperatorItem[]::new)), List.of(), List.of())
                            .rows("en", clock, 80, 24, Set.of());

        assertAll(
                            () -> assertEquals(1, rows.stream().filter(row -> row.id()
                                                .startsWith(ProjectsOverviewLevel.GROUP_PREFIX)).count(), rows.toString()),
                            () -> assertTrue(rows.stream().noneMatch(row -> row.id()
                                                .startsWith(ProjectsOverviewLevel.MORE_PREFIX)), rows.toString()));
    }

    @ParameterizedTest(name = "{0} rows")
    @ValueSource(ints = {20, 21, 22, 24})
    @DisplayName("the needs are reached with the arrows however low the view is, folded to their heading too (CR2-061)")
    void needsStayReachableInALowView(int height) {
        var plans = new ArrayList<ActivePlanSummary>();
        var endedItems = new ArrayList<EndedWorkItem>();
        for (int index = 1; index <= 9; index++) {
            plans.add(plan("plan-" + index, Generators.letterStrings(5, 12).next(), "execute", "running", 1, 2, null));
            plans.add(plan("paused-" + index, Generators.letterStrings(5, 12).next(), "execute", "paused", 1, 2, null));
            endedItems.add(endedItem("ended-" + index, Generators.letterStrings(5, 12).next(), "merged", 60 + index, index));
        }
        var findings = new NeedsOperatorItem(NeedsOperatorKind.FINDINGS, null, null,
                            new WorkLocation("epic-1", "Epic One", null), null, baseInstant.minusSeconds(15), "epic");
        var items = needsPage(decisionItem("Q-1", "One", 10), findings, conditionItem("plan-c", "Two", 20),
                            setupItem("proj-a", "Three", 30));
        var rows = level(items, List.of(detail("proj-a", plans)), List.of(ended("proj-a", endedItems)))
                            .rows("en", clock, 80, height, Set.of());
        var needsSlice = rows.subList(0, rowIndex(rows, ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_RUNS)));
        long groups = needsSlice.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.GROUP_PREFIX)).count();
        var more = needsSlice.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.MORE_PREFIX)).toList();

        assertAll(
                            () -> assertTrue(rows.size() <= height - 4, rows.toString()),
                            () -> assertTrue(needsSlice.stream().anyMatch(TuiRow::selectable), needsSlice.toString()),
                            () -> assertEquals(groups == 4 || groups == 0 ? List.of() : List.of((4 - groups) + " more"),
                                                more.stream().map(row -> row.line().strip()).toList(), rows.toString()));
    }

    @Test
    @DisplayName("an unfolded group hides no other group where the view is full: its needs give way (CR2-061)")
    void unfoldedGroupHidesNoOther() {
        var plans = new ArrayList<ActivePlanSummary>();
        var endedItems = new ArrayList<EndedWorkItem>();
        for (int index = 1; index <= 9; index++) {
            plans.add(plan("plan-" + index, Generators.letterStrings(5, 12).next(), "execute", "running", 1, 2, null));
            plans.add(plan("paused-" + index, Generators.letterStrings(5, 12).next(), "execute", "paused", 1, 2, null));
            endedItems.add(endedItem("ended-" + index, Generators.letterStrings(5, 12).next(), "merged", 60 + index, index));
        }
        var items = new ArrayList<NeedsOperatorItem>();
        for (int index = 1; index <= 5; index++) {
            items.add(decisionItem("Q-" + index, Generators.letterStrings(5, 12).next(), 60 + index));
        }
        items.add(conditionItem("plan-c", "Two", 20));
        items.add(setupItem("proj-a", "Three", 30));
        var rows = level(needsPage(items.toArray(NeedsOperatorItem[]::new)), List.of(detail("proj-a", plans)),
                            List.of(ended("proj-a", endedItems))).rows("en", clock, 80, 24, Set.of(OverviewGroup.DECIDE));

        assertEquals(3, rows.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.GROUP_PREFIX)).count(),
                            rows.toString());
    }

    @Test
    @DisplayName("the selection of a band folded to its heading leaves the heading once its rows are shown (CR2-062)")
    void selectionLeavesTheUnfoldedHeading() {
        var heading = ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_NEEDS);
        var stack = new TuiViewStack();
        stack.push(TuiLevel.root(TuiLevel.Kind.OVERVIEW, "Overview"),
                            List.of(new TuiRow(heading, List.of(TuiSegment.plain("Needs you 1")), null, false, true)), null);
        var folded = stack.selected();
        var item = decisionItem("Q-1", "One", 10);

        stack.refresh(level(needsPage(item), List.of(), List.of()).rows("en", clock, 120, 24, Set.of()));
        stack.select(heading);

        var selected = stack.selected();
        assertAll(
                            () -> assertEquals(heading, folded == null ? null : folded.id()),
                            () -> assertEquals(ProjectsOverviewLevel.rowIdOf(item), selected == null ? null : selected.id()));
    }

    @ParameterizedTest(name = "{0} columns")
    @ValueSource(ints = {80, 120})
    @DisplayName("a filter keeps the name of the group a matching need stands in at every width (CR2-059)")
    void filterKeepsTheGroupName(int columns) {
        var subject = Generators.letterStrings(8, 12).next();
        var rows = level(needsPage(decisionItem("Q-1", subject, 60), conditionItem("plan-c", "Two", 20)), List.of(),
                            List.of()).rows("en", clock, columns, 24, Set.of(), subject);
        var stack = new TuiViewStack();
        stack.push(TuiLevel.root(TuiLevel.Kind.OVERVIEW, "Overview"), rows, null);
        stack.filter(subject);

        assertEquals(List.of(ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_NEEDS),
                                                ProjectsOverviewLevel.SUBHEAD_PREFIX + "decide__",
                                                ProjectsOverviewLevel.rowIdOf(decisionItem("Q-1", subject, 60))),
                            stack.visibleRows().stream().map(TuiRow::id).toList());
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"en", "de"})
    @DisplayName("the next step of the empty overview is whole at 80 columns (CR2-082)")
    void emptyOverviewIsWholeAt80Columns(String locale) throws Exception {
        var projects = new ArrayList<ProjectSummary>();
        for (int index = 1; index <= 120; index++) {
            projects.add(ProjectSummary.fromJson("{\"project_id\":\"p" + index + "\",\"display_name\":\"P\"}"));
        }

        var fix = new ProjectsOverviewLevel(projects).rows(locale, clock).get(1).line();

        assertAll(
                            () -> assertTrue(fix.contains("120"), fix),
                            () -> assertTrue(TuiLayout.displayWidth(fix) <= 77, fix));
    }

    @Test
    @DisplayName("the selection starts on the first need row, not on the band heading (CR2-062)")
    void firstSelectableStartsOnFirstNeed() {
        var item = decisionItem("Q-1", "Plan One", 60);
        var level = level(needsPage(item), List.of(detail("proj-a", List.of(
                            plan("plan-run", "Fix Relay", "execute", "running", 1, 2, null)))), List.of());
        var rows = level.rows("en", clock, 120, 30, Set.of());

        var stack = new TuiViewStack();
        stack.push(TuiLevel.root(TuiLevel.Kind.OVERVIEW, "Overview"), rows, null);

        var selected = stack.selected();

        assertEquals(ProjectsOverviewLevel.rowIdOf(item), selected == null ? null : selected.id());
    }

    @Test
    @DisplayName("an unused band's rows go to the band that is cut (CR2-061)")
    void bandLimitsGiveUnusedRowsToCutBands() {
        var items = new NeedsOperatorItem[20];
        for (int index = 1; index <= 20; index++) {
            items[index - 1] = decisionItem("Q-" + index, "Need " + index, 60 + index);
        }
        var level = level(needsPage(items), List.of(detail("proj-a", List.of(
                            plan("plan-run", "Fix Relay", "execute", "running", 1, 2, null)))), List.of());
        var rows = level.rows("en", clock, 120, 40, Set.of());
        long needRows = rows.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.NEEDS_ITEM_PREFIX))
                            .count();

        assertEquals(20, needRows, rows.toString());
    }

    @Test
    @DisplayName("the more row counts hidden needs only and keeps every group row visible (CR2-065)")
    void hiddenNeedsCountCountsNeedsOnly() {
        var items = new ArrayList<NeedsOperatorItem>();
        for (int index = 1; index <= 8; index++) {
            items.add(decisionItem("Q-" + index, "Decide " + index, 60 + index));
        }
        for (int index = 1; index <= 4; index++) {
            items.add(new NeedsOperatorItem(NeedsOperatorKind.FINDINGS, null, null,
                                new WorkLocation("epic-1", "Epic One", null), null,
                                baseInstant.minusSeconds(60 + index), "epic"));
        }
        for (int index = 1; index <= 3; index++) {
            items.add(conditionItem("plan-c" + index, "Cond " + index, 60 + index));
        }
        for (int index = 1; index <= 3; index++) {
            items.add(cleanupItem(60 + index));
        }
        var level = level(needsPage(items.toArray(NeedsOperatorItem[]::new)), List.of(), List.of());
        var rows = level.rows("en", clock, 80, 12, Set.of(OverviewGroup.DECIDE));
        var groups = rows.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.GROUP_PREFIX)).toList();
        var more = rows.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.MORE_PREFIX)).toList();
        long shownNeeds = rows.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.NEEDS_ITEM_PREFIX))
                            .count();

        assertAll(
                            () -> assertEquals(4, groups.size(), rows.toString()),
                            () -> assertEquals(1, more.size(), rows.toString()),
                            () -> assertTrue(more.getFirst().line().contains((8 - shownNeeds) + " more"),
                                                more.getFirst().line() + " for " + shownNeeds + " shown needs"));
    }

    @Test
    @DisplayName("an unfolded group carries no number on its need rows below 120 columns (CR2-066)")
    void unfoldedNeedRowsCarryNoNumber() {
        var level = level(needsPage(decisionItem("Q-1", "Plan One", 60),
                            decisionItem("Q-2", "Plan Two", 50)), List.of(), List.of());
        var rows = level.rows("en", clock, 80, 24, Set.of(OverviewGroup.DECIDE));
        var need = rows.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.NEEDS_ITEM_PREFIX))
                            .findFirst().orElseThrow(() -> new AssertionError("no need row: " + rows));
        var number = need.layout().cells().stream().filter(cell -> cell.kind() == RowLayout.Kind.NUMBER)
                            .map(RowLayout.Cell::text).findFirst().orElse("");

        assertTrue(number.isBlank(), "no number on an unfolded need row below 120 columns: " + need.line());
    }

    @Test
    @DisplayName("group names are bold below 120 columns (CR2-100)")
    void groupNamesAreBold() {
        var level = level(needsPage(decisionItem("Q-1", "Plan One", 60)), List.of(), List.of());
        var rows = level.rows("en", clock, 80, 24, Set.of());
        var group = rows.stream().filter(row -> row.id().startsWith(ProjectsOverviewLevel.GROUP_PREFIX))
                            .findFirst().orElseThrow(() -> new AssertionError("no group row: " + rows));

        assertTrue(group.segments().stream()
                                                .anyMatch(segment -> segment.text().contains("Decide")
                                                                    && segment.role() == Style.Role.PLACE),
                            group.line() + " segments: " + group.segments());
    }

    @Test
    @DisplayName("the empty overview names project add without projects, says it in two rows, and counts only enrolled projects (CR2-075, CR2-082, CR2-369)")
    void emptyOverviewNamesEnrolAndCountsEnrolled() throws Exception {
        var noProjects = new ProjectsOverviewLevel(List.of());
        var noRows = noProjects.rows("en", clock);
        var enrolled = ProjectSummary.fromJson("{\"project_id\":\"a\",\"display_name\":\"A\"}");
        var released = ProjectSummary.fromJson("{\"project_id\":\"b\",\"display_name\":\"B\",\"is_released\":true}");
        var withProjects = new ProjectsOverviewLevel(List.of(enrolled, released));
        var rows = withProjects.rows("en", clock);

        assertAll(
                            () -> assertEquals(2, noRows.size(), noRows.toString()),
                            () -> assertTrue(noRows.get(1).line().contains("project add <path>"),
                                                noRows.toString()),
                            () -> assertFalse(noRows.stream().anyMatch(row -> row.line().contains("plan add")),
                                                noRows.toString()),
                            () -> assertTrue(rows.get(1).line().contains("lists the 1 enrolled"), rows.toString()),
                            () -> assertTrue(rows.get(1).line().contains("\u2192"), rows.toString()));
    }

    @Test
    @DisplayName("plans that run inside an epic are in Runs now and in the header (CR2-073)")
    void epicPlansRunInRunsNow() throws Exception {
        var detail = ProjectDetailResponse.fromJson("{\"project_id\":\"p\",\"display_name\":\"P\",\"plans\":[],"
                            + "\"epics\":[{\"epic_id\":\"e\",\"title\":\"Epic\",\"running_plans_count\":1,"
                            + "\"staged_plans_count\":0,\"plans_done\":0,\"plans_total\":1,"
                            + "\"plans\":[{\"plan_id\":\"ep-plan\",\"title\":\"Epic Plan\","
                            + "\"current_phase\":\"execute\",\"phase_state\":\"running\"}]}],"
                            + "\"alongside_landings\":[]}");
        var level = level(needsPage(), List.of(detail), List.of());
        var rows = level.rows("en", clock, 120, 30, Set.of());

        assertAll(
                            () -> assertTrue(rows.stream().anyMatch(row -> row.line().contains("Epic Plan")),
                                                rows.toString()),
                            () -> assertEquals(1, OverviewFullScreenApp.overviewHeaderCounts(level)[1]));
    }

    @Test
    @DisplayName("a plan that waits for you and is in no need item is shown in Waits (CR2-215)")
    void waitingPlanWithoutNeedIsInWaits() {
        var waiting = plan("plan-wait", "Wait Alone", "execute", "waiting_for_you", 0, 0, null);
        var level = new ProjectsOverviewLevel(List.of(),
                            new NeedsOperatorPage(1, 1, false, false, 0, List.of()), null, null,
                            List.of(detail("proj-a", List.of(waiting))), List.of());
        var rows = level.rows("en", clock, 120, 30, Set.of());

        assertAll(
                            () -> assertTrue(rows.stream().anyMatch(row -> "plan-wait".equals(row.id())
                                                && row.line().contains("Wait Alone")), rows.toString()),
                            () -> assertTrue(rows.stream().anyMatch(row -> row.id()
                                                                    .equals(ProjectsOverviewLevel.bandRowId(ProjectsOverviewLevel.BAND_WAITS))),
                                                rows.toString()),
                            () -> assertEquals(1, OverviewFullScreenApp.overviewHeaderCounts(level)[2],
                                                "the header counts what the band holds"));
    }

    private static int rowIndex(List<TuiRow> rows, String id) {
        var index = rows.indexOf(rows.stream().filter(row -> row.id().equals(id)).findFirst().orElseThrow());
        assertTrue(index >= 0);
        return index;
    }

    private static int nextBandIndex(List<TuiRow> rows, int headingIndex) {
        for (int index = headingIndex + 1; index < rows.size(); index++) {
            if (rows.get(index).id().startsWith(ProjectsOverviewLevel.BAND_PREFIX)) {
                return index;
            }
        }
        return rows.size();
    }

    private static List<String> lines(List<TuiRow> rows) {
        return rows.stream().map(row -> row.line().stripTrailing()).toList();
    }

    private static String compose(TuiRow row, int columns) {
        var layout = assertNotNullAndGet(row.layout());
        return layout.compose(columns, false, false).stream().map(TuiSegment::text)
                            .collect(Collectors.joining()).stripTrailing();
    }

    private static RowLayout assertNotNullAndGet(RowLayout layout) {
        assertNotNull(layout, "a need row carries a layout");
        return layout;
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"en, off track: repeating", "de, vom Weg ab: wiederholend"})
    @DisplayName("a plan off track says so whole at 80 columns, before its phase and its time (CR2-072)")
    void offTrackIsWholeAt80Columns(String locale, String signal) {
        var title = Generators.letterStrings(60, 80).next();
        var plan = new ActivePlanSummary("plan-run", title, "execute", "running", null, null,
                            baseInstant.minusSeconds(90_000), 2, 3, null, null, null, null, "repeating",
                            null, null, null, null, null, null, null, false);
        var rows = level(needsPage(), List.of(detail("proj-a", List.of(plan))), List.of())
                            .rows(locale, clock, 80, 24, Set.of());

        var row = rows.stream().filter(candidate -> "plan-run".equals(candidate.id())).findFirst().orElseThrow();

        var drawn = row.layout().compose(78, false).stream().map(TuiSegment::text).collect(Collectors.joining());
        assertTrue(drawn.contains(signal), drawn);
    }

    private NeedsOperatorItem decisionItem(String id, String planTitle, long secondsAgo) {
        return new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/fix-relay/decisions/" + id,
                            new WorkLocation("proj-a", "Project Alpha", null), null,
                            new WorkLocation("plan-" + id.toLowerCase(), planTitle, null),
                            baseInstant.minusSeconds(secondsAgo), "plan");
    }

    private NeedsOperatorItem conditionItem(String planId, String planTitle, long secondsAgo) {
        return new NeedsOperatorItem(NeedsOperatorKind.CONDITION, null, null, null,
                            new WorkLocation(planId, planTitle, null), baseInstant.minusSeconds(secondsAgo), "plan");
    }

    private NeedsOperatorItem setupItem(String projectId, String title, long secondsAgo) {
        return new NeedsOperatorItem(NeedsOperatorKind.SETUP, null,
                            new WorkLocation(projectId, title, null), null, null,
                            baseInstant.minusSeconds(secondsAgo), "nothing");
    }

    private NeedsOperatorItem cleanupItem(long secondsAgo) {
        return new NeedsOperatorItem(NeedsOperatorKind.CLEANUP_DUE, "/api/v1/system/cleanup", null, null, null,
                            baseInstant.minusSeconds(secondsAgo), "nothing");
    }

    private static NeedsOperatorPage needsPage(NeedsOperatorItem... items) {
        return new NeedsOperatorPage(1, 1, false, false, items.length, List.of(items));
    }

    private static ProjectsOverviewLevel level(NeedsOperatorPage needs, List<ProjectDetailResponse> details,
                        List<EndedWorkPage> ended) {
        return new ProjectsOverviewLevel(List.of(), needs, null, null, details, ended);
    }

    private static ProjectDetailResponse detail(String projectId, List<ActivePlanSummary> plans) {
        return new ProjectDetailResponse(projectId, projectId, plans, List.of(), List.of(), null);
    }

    private static ActivePlanSummary plan(String id, String title, String phase, String state, int done,
                        int total, String needsKind) {
        return new ActivePlanSummary(id, title, phase, state, null, null, null, done, total, null, null,
                            null, null, null, needsKind, needsKind == null ? null : 1, null, null, null, null, null, false);
    }

    private static EndedWorkPage ended(String projectId, List<EndedWorkItem> items) {
        return new EndedWorkPage(projectId, items, 1, 1, false, false, null);
    }

    private static EndedWorkItem endedItem(String id, String title, String outcome, long secondsAgo,
                        Integer prNumber) {
        var instant = Instant.parse("2026-10-20T12:00:00Z").minusSeconds(secondsAgo);
        return new EndedWorkItem(id, "plan", title, outcome, null, prNumber, null, null, instant, null);
    }
}

/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.reports;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.report.ReportFrom;
import de.planmarshall.api.report.ReportItem;
import de.planmarshall.api.report.ReportKind;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiSegment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("the report time has its own column (TE-225)")
class ReportsTimeColumnD4Test {

    private static final Instant NOW = Instant.parse("2026-10-16T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private static ReportItem report(String id, String subject, Instant created) {
        return new ReportItem(id, new ReportFrom("pm-mcp-clients", null, null), ReportKind.PLAN_ENDED,
                            subject, Map.of(), null, created, created, null, null, null, null);
    }

    @Test
    @DisplayName("two reports with subjects of different lengths start their time at the same column")
    void timesShareOneColumn() {
        var shortSubject = report("rep-1", "ended: merged", NOW.minusSeconds(3600));
        var longSubject = report("rep-2", "ended: merged with a much longer subject line", NOW.minusSeconds(7200));

        List<TuiRow> rows = new ReportsLevel(List.of(shortSubject, longSubject), 2).rows("en", CLOCK);
        String first = rows.stream().filter(row -> "report:rep-1".equals(row.id())).findFirst().orElseThrow().line();
        String second = rows.stream().filter(row -> "report:rep-2".equals(row.id())).findFirst().orElseThrow().line();
        int firstTime = first.indexOf("today 11:00");
        int secondTime = second.indexOf("today 10:00");

        assertAll(
                            () -> assertTrue(firstTime > 0, first),
                            () -> assertTrue(secondTime > 0, second),
                            () -> assertEquals(firstTime, secondTime, first + " / " + second));
    }

    @Test
    @DisplayName("the sent time is shown as a clock time, never repeating the created age (TE-225)")
    void sentTimeDoesNotRepeatTheCreatedAge() {
        var item = new ReportItem("rep-1", new ReportFrom("pm-mcp-clients", null, null), ReportKind.PLAN_ENDED,
                            "ended: merged", Map.of(), null, Instant.parse("2026-08-03T10:00:00Z"),
                            Instant.parse("2026-08-03T10:05:00Z"), null, null, null, null);
        var level = new ReportsLevel(List.of(item), 1);
        var line = level.rows("en", Clock.fixed(Instant.parse("2026-10-01T12:00:00Z"), ZoneOffset.UTC)).stream()
                            .filter(row -> "report:rep-1".equals(row.id())).findFirst().orElseThrow().line();

        assertAll(
                            () -> assertTrue(line.contains("sent 10:05"), line),
                            () -> assertFalse(line.contains("sent last month"), line),
                            () -> assertFalse(line.contains("sent 59 d ago"), line));
    }

    @Test
    @DisplayName("a sent time that displays the same as the created time is not repeated (TE-225)")
    void repeatedDisplayedSentTimeIsOmitted() {
        var item = new ReportItem("rep-1", new ReportFrom("pm-mcp-clients", null, null), ReportKind.PLAN_ENDED,
                            "ended: merged", Map.of(), null, Instant.parse("2026-10-16T11:20:00Z"),
                            Instant.parse("2026-10-16T11:25:00Z"), null, null, null, null, null, "today 11:20");
        var line = new ReportsLevel(List.of(item), 1)
                            .rows("en", Clock.fixed(NOW, ZoneOffset.UTC)).stream()
                            .filter(row -> "report:rep-1".equals(row.id())).findFirst().orElseThrow().line();

        assertAll(
                            () -> assertTrue(line.contains("today 11:20"), line),
                            () -> assertFalse(line.contains("sent "), line));
    }

    @Test
    @DisplayName("an immediate and a delayed-delivery row start their time at the same column (TE-225)")
    void mixedImmediateAndDelayedTimesShareOneColumn() {
        var immediate = new ReportItem("rep-1", new ReportFrom("pm-mcp-clients", null, null), ReportKind.PLAN_ENDED,
                            "ended: merged", Map.of(), null, Instant.parse("2026-10-16T11:20:00Z"),
                            Instant.parse("2026-10-16T11:20:00Z"), null, null, null, null);
        var delayed = new ReportItem("rep-2", new ReportFrom("pm-mcp-clients", null, null), ReportKind.PLAN_ENDED,
                            "ended: merged", Map.of(), null, Instant.parse("2026-10-16T11:20:00Z"),
                            Instant.parse("2026-10-16T11:25:00Z"), null, null, null, null);
        var rows = new ReportsLevel(List.of(immediate, delayed), 2).rows("en", Clock.fixed(NOW, ZoneOffset.UTC));
        var first = rows.stream().filter(row -> "report:rep-1".equals(row.id())).findFirst().orElseThrow()
                            .layout().compose(77, true, false).stream().map(TuiSegment::text)
                            .reduce("", String::concat);
        var second = rows.stream().filter(row -> "report:rep-2".equals(row.id())).findFirst().orElseThrow()
                            .layout().compose(77, true, false).stream().map(TuiSegment::text)
                            .reduce("", String::concat);

        assertAll(
                            () -> assertTrue(first.contains("today 11:20"), first),
                            () -> assertTrue(second.contains("sent 11:25"), second),
                            () -> assertEquals(first.indexOf("today 11:20"), second.indexOf("today 11:20"),
                                                first + " / " + second),
                            () -> assertTrue(TuiLayout.displayWidth(first) <= 77, first),
                            () -> assertTrue(TuiLayout.displayWidth(second) <= 77, second));
    }

    @Test
    @DisplayName("the created and sent time stay whole at 80 columns beside a long subject (TE-205, TE-225)")
    void timeColumnStaysWholeAtEighty() {
        var longSubject = "ended: merged with a much longer subject that fills the subject cell";
        var item = new ReportItem("rep-1", new ReportFrom("pm-mcp-clients", null, null), ReportKind.PLAN_ENDED,
                            longSubject, Map.of(), null, Instant.parse("2026-10-16T11:20:00Z"),
                            Instant.parse("2026-10-16T11:25:00Z"), null, null, null, null);
        var row = new ReportsLevel(List.of(item), 1).rows("en", Clock.fixed(NOW, ZoneOffset.UTC)).stream()
                            .filter(candidate -> "report:rep-1".equals(candidate.id())).findFirst().orElseThrow();
        var rendered = row.layout().compose(77, true, false).stream().map(TuiSegment::text)
                            .reduce("", String::concat);

        assertAll(
                            () -> assertTrue(rendered.contains("today 11:20"), rendered),
                            () -> assertTrue(rendered.contains("sent 11:25"), rendered),
                            () -> assertTrue(TuiLayout.displayWidth(rendered) <= 77, rendered));
    }
}

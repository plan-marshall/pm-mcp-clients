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

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.report.ReportItem;
import de.planmarshall.operator.OutputSafety;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiRow;

/**
 * The unread reports as a level of the full-screen view
 * ({@code doc/design/terminal-client/24-reports.adoc#full-screen}).
 *
 * <p>The level groups the reports the runtime served by project, then by epic, then by plan, in the
 * order the runtime delivered them: the newest first, and a group ordered by its newest report. A
 * group is a heading and not a report, so the selection skips it.
 *
 * <p>The model is pure: it turns a page of reports into rows and knows nothing about the runtime.
 * Marking a report read is the caller's act; {@link #without(String)} returns the level without the
 * report, so the row leaves at once and with it the selection moves to its neighbour.
 *
 * @param reports     the unread reports of the page, newest first
 * @param unreadCount the runtime's count of unread reports across all pages
 */
public record ReportsLevel(List<ReportItem> reports, int unreadCount) {

    /** The prefix of the row id of a report. */
    public static final String REPORT_PREFIX = "report:";

    /** The prefix of the row id of a project's heading. */
    public static final String PROJECT_GROUP_PREFIX = "group:project:";

    /** The prefix of the row id of an epic's heading. */
    public static final String EPIC_GROUP_PREFIX = "group:epic:";

    /** The row id of the line that says there is nothing to show. */
    public static final String EMPTY_ROW_ID = "__empty__";

    private static final String MACHINE_GROUP = "__machine__";
    private static final String DOT = Glyphs.SEP;
    private static final String PLAN_GLYPH = Glyphs.PLAN + " ";
    private static final String PROJECT_GLYPH = Glyphs.SQUARE + " ";
    private static final String EPIC_GLYPH = Glyphs.EPIC + " ";
    private static final String PROJECT_INDENT = "  ";
    private static final String REPORT_INDENT = "    ";

    /**
     * @param reports     the unread reports of the page, newest first
     * @param unreadCount the runtime's count of unread reports across all pages
     */
    public ReportsLevel {
        reports = List.copyOf(Objects.requireNonNull(reports, "reports"));
        unreadCount = Math.max(0, unreadCount);
    }

    /**
     * @param locale the interface locale
     * @return the header of the level
     */
    public String breadcrumb(String locale) {
        var shown = reports.size();
        var older = Math.max(0, unreadCount - shown);
        if (older > 0) {
            return MessageCatalogue.format(locale, "operator.reports.title_with_older",
                                Map.of("shown", shown, "older", older));
        }
        return MessageCatalogue.format(locale, "operator.reports.title", Map.of("count", unreadCount));
    }

    /**
     * @param rowId the row id
     * @return {@code true} when the row is a group heading rather than a report
     */
    public static boolean isHeading(String rowId) {
        return rowId.startsWith(PROJECT_GROUP_PREFIX) || rowId.startsWith(EPIC_GROUP_PREFIX);
    }

    /**
     * @param rowId the row id
     * @return the report id of the row, or {@code null} when the row is no report
     */
    public static @Nullable String reportIdOf(String rowId) {
        return rowId.startsWith(REPORT_PREFIX) ? rowId.substring(REPORT_PREFIX.length()) : null;
    }

    /**
     * @param rowId the row id
     * @return the report of the row, or {@code null} when the row is no report
     */
    public @Nullable ReportItem reportOf(String rowId) {
        var id = reportIdOf(rowId);
        if (id == null) {
            return null;
        }
        return reports.stream().filter(report -> report.id().equals(id)).findFirst().orElse(null);
    }

    /**
     * @param rows the visible rows of the level
     * @return the ids of the reports those rows show, in order
     */
    public static List<String> reportIdsIn(List<TuiRow> rows) {
        var ids = new ArrayList<String>(rows.size());
        for (var row : rows) {
            var id = reportIdOf(row.id());
            if (id != null) {
                ids.add(id);
            }
        }
        return ids;
    }

    /**
     * @param locale the interface locale
     * @return the rows of the level, with a heading per project and per epic
     */
    public List<TuiRow> rows(String locale) {
        return rows(locale, Clock.systemDefaultZone());
    }

    /**
     * @param locale the interface locale
     * @param clock  the clock the ages count from
     * @return the rows of the level, with a heading per project and per epic
     */
    public List<TuiRow> rows(String locale, Clock clock) {
        Objects.requireNonNull(clock, "clock");
        var rows = new ArrayList<TuiRow>();
        if (reports.isEmpty()) {
            rows.add(TuiRow.message(EMPTY_ROW_ID,
                                MessageCatalogue.format(locale, "operator.reports.empty_level", Map.of())));
            return rows;
        }

        var byProject = new LinkedHashMap<String, List<ReportItem>>();
        for (var report : reports) {
            byProject.computeIfAbsent(projectKey(report), _ -> new ArrayList<>()).add(report);
        }
        var timeReserve = reports.stream().mapToInt(report -> TuiLayout.displayWidth(timeText(locale, report, clock)))
                            .max().orElse(0);
        for (var projectEntry : byProject.entrySet()) {
            rows.add(TuiRow.leaf(PROJECT_GROUP_PREFIX + projectEntry.getKey(),
                                sanitize(projectTitle(locale, projectEntry.getValue()))));
            appendProject(rows, locale, projectEntry.getKey(), projectEntry.getValue(), clock, timeReserve);
        }
        return rows;
    }

    private void appendProject(List<TuiRow> rows, String locale, String projectKey, List<ReportItem> projectReports,
                        Clock clock, int timeReserve) {
        var byEpic = new LinkedHashMap<String, List<ReportItem>>();
        var planOnly = new ArrayList<ReportItem>();
        var projectLevel = new ArrayList<ReportItem>();
        for (var report : projectReports) {
            var epic = trimToNull(report.from().epicId());
            var plan = trimToNull(report.from().planId());
            if (epic != null) {
                byEpic.computeIfAbsent(epic, _ -> new ArrayList<>()).add(report);
            } else if (plan != null) {
                planOnly.add(report);
            } else {
                projectLevel.add(report);
            }
        }

        for (var epicEntry : byEpic.entrySet()) {
            rows.add(TuiRow.leaf(EPIC_GROUP_PREFIX + projectKey + "/" + epicEntry.getKey(),
                                PROJECT_INDENT + EPIC_GLYPH + sanitize(epicEntry.getKey())));
            for (var report : epicEntry.getValue()) {
                rows.add(reportRow(locale, report, REPORT_INDENT, clock, timeReserve));
            }
        }
        for (var report : planOnly) {
            rows.add(reportRow(locale, report, PROJECT_INDENT, clock, timeReserve));
        }
        for (var report : projectLevel) {
            rows.add(reportRow(locale, report, PROJECT_INDENT, clock, timeReserve));
        }
    }

    private static String timeText(String locale, ReportItem report, Clock clock) {
        var created = sanitize(report.localizedCreated(locale, clock));
        var sent = sanitize(report.localizedSent(locale, clock));
        if (report.isSentLater() && !sent.equals(created)) {
            return created + DOT + MessageCatalogue.format(locale, "report.list.sent_at", Map.of("time", sent));
        }
        return created;
    }

    private static TuiRow reportRow(String locale, ReportItem report, String indent, Clock clock, int timeReserve) {
        var plan = trimToNull(report.from().planId());
        var epic = trimToNull(report.from().epicId());
        String name;
        if (plan != null) {
            name = plan;
        } else if (epic != null) {
            name = epic;
        } else {
            name = MessageCatalogue.format(locale, "report.list.project_level", Map.of());
        }
        var glyph = plan == null && epic == null ? PROJECT_GLYPH : PLAN_GLYPH;
        var time = timeText(locale, report, clock);
        return TuiRow.laidOut(REPORT_PREFIX + report.id(),
                            RowLayout.builder()
                                                .id(indent + glyph + sanitize(name))
                                                // The row's own cell names the plan; the subject says it no second time.
                                                .title(ReportSubjects.withoutName(sanitize(report.localizedSubject(locale)),
                                                                    sanitize(name)), ReportRoles.subjectRole(report))
                                                .idColumns(TuiLayout.REPORT_ID_COLUMNS)
                                                .titleColumns(TuiLayout.REPORT_SUBJECT_COLUMNS)
                                                .facts(time)
                                                .factsReserve(timeReserve)
                                                .build(),
                            details(report), false, true);
    }

    private static String details(ReportItem report) {
        var parts = new ArrayList<String>(2);
        var body = trimToNull(report.body());
        if (body != null) {
            parts.add(sanitize(body));
        }
        parts.add(sanitize(report.id()));
        return String.join(DOT, parts);
    }

    private static String projectKey(ReportItem report) {
        return report.from().isSystem() ? MACHINE_GROUP : report.from().projectId();
    }

    private static String projectTitle(String locale, List<ReportItem> projectReports) {
        var first = projectReports.getFirst();
        if (first.from().isSystem()) {
            return MessageCatalogue.format(locale, "report.list.machine", Map.of());
        }
        var title = trimToNull(first.from().projectTitle());
        return title != null ? title : first.from().projectId();
    }

    private static @Nullable String trimToNull(@Nullable String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static String sanitize(@Nullable String text) {
        return text == null ? "" : OutputSafety.stripControlSequences(text);
    }

    /**
     * @param reportId the report that was read
     * @return the level without that report, one unread fewer
     */
    public ReportsLevel without(String reportId) {
        var remaining = reports.stream().filter(report -> !report.id().equals(reportId)).toList();
        return new ReportsLevel(remaining, unreadCount - (remaining.size() == reports.size() ? 0 : 1));
    }

    /**
     * @param reportIds the reports that were read
     * @return the level without those reports, as many unread fewer
     */
    public ReportsLevel withoutAll(List<String> reportIds) {
        var remaining = reports.stream().filter(report -> !reportIds.contains(report.id())).toList();
        return new ReportsLevel(remaining, unreadCount - (reports.size() - remaining.size()));
    }

    /**
     * The report the selection moves to when the given one leaves the level: the next report, or
     * the one before it when it was the last.
     *
     * @param reportId the report that leaves
     * @param locale   the interface locale
     * @return the row id of its neighbour, or {@code null} when no report is left
     */
    public @Nullable String neighbourOf(String reportId, String locale) {
        var ids = reportIdsIn(rows(locale));
        int index = ids.indexOf(reportId);
        if (index < 0) {
            return null;
        }
        if (index + 1 < ids.size()) {
            return REPORT_PREFIX + ids.get(index + 1);
        }
        return index > 0 ? REPORT_PREFIX + ids.get(index - 1) : null;
    }
}

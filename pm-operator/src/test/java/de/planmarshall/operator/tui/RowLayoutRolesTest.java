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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.project.EnrolledProject;
import de.planmarshall.api.project.ProjectExplorer;
import de.planmarshall.api.project.ProjectReadiness;
import de.planmarshall.api.report.ReportFrom;
import de.planmarshall.api.report.ReportItem;
import de.planmarshall.api.report.ReportKind;
import de.planmarshall.api.system.SystemSnapshot;
import de.planmarshall.api.system.SystemWindow;
import de.planmarshall.operator.OperatorStyle;
import de.planmarshall.operator.overview.ProjectWorkLevel;
import de.planmarshall.operator.planview.PlanFacts;
import de.planmarshall.operator.planview.PlanViewLevel;
import de.planmarshall.operator.projects.ProjectsExplorerLevel;
import de.planmarshall.operator.reports.ReportsLevel;
import de.planmarshall.operator.system.SystemLevel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The role of every cell the shared grid draws (D3): the state glyph by its state, the need, the id
 * and the facts dim. Each view's own rows are read through {@link TuiRow#segments()}, which a row
 * carries composed at the grid's width beside its layout. The scenario's input data comes from
 * {@link Generators}; the wording the tests name is the contract and stays literal.
 */
@DisplayName("the row roles of the shared column grid")
@EnableGeneratorController
class RowLayoutRolesTest {

    private static final String PROJECT = "p" + word();
    private static final String TREE_PLAN = "tree" + word();
    private static final String TREE_TITLE = "P" + word();
    private static final String TREE_NODE = "n" + word();
    private static final String TASK_ROLE = "role" + word();
    private static final String TASK_HARNESS = "harness" + word();
    private static final String TASK_MODEL = "model" + word();
    private static final String TASK_DONE = "TASK-" + word();
    private static final String TASK_FAILED = "TASK-" + word();
    private static final String TASK_WAITING = "TASK-" + word();
    private static final String REPORT_ID = "rep" + word();
    private static final String PLAN_DONE = "done" + word();
    private static final String PLAN_FAILED = "failed" + word();
    private static final String PLAN_ATTENTION = "attention" + word();
    private static final String PLAN_ATTENTION_TWO = "second" + word();
    private static final String WORKER_ROLE = "role" + word();
    private static final String WORKER_HARNESS = "harness" + word();
    private static final String WORKER_MODEL = "model" + word();
    private static final String WORKER_PLAN = "plan" + word();
    private static final String REPORT_PLAN = "report" + word();

    private static final String PLAN_TREE = """
                        {"plan_id":"%1$s","title":"%2$s","project":{"project_id":"%3$s","display_name":"%3$s"},
                          "current_phase":"execute","phase_state":"running",
                          "nodes":[
                            {"node_id":"%7$s","title":"%11$s","kind":"phase","state":"running",
                             "leaf_tasks":[
                               {"task_id":"%4$s","role":"%8$s","harness":"%9$s","model":"%10$s","attempt":1,
                                "status":"done","outcome":"success"},
                               {"task_id":"%5$s","role":"%8$s","harness":"%9$s","model":"%10$s","attempt":1,
                                "status":"failed","outcome":"failure"},
                               {"task_id":"%6$s","role":"%8$s","harness":"%9$s","model":"%10$s","attempt":1,
                                "status":"waiting"}]}],
                          "current_position_path":["%7$s","%4$s"]}
                        """.formatted(TREE_PLAN, TREE_TITLE, PROJECT, TASK_DONE, TASK_FAILED, TASK_WAITING,
                        TREE_NODE, TASK_ROLE, TASK_HARNESS, TASK_MODEL, "phase " + word());

    private static final String DETAIL = """
                        {"project_id":"%1$s","display_name":"%1$s",
                          "plans":[
                            {"plan_id":"%2$s","title":"%6$s","current_phase":"execute","phase_state":"done"},
                            {"plan_id":"%3$s","title":"%7$s","current_phase":"execute","phase_state":"failed"},
                            {"plan_id":"%4$s","title":"%8$s","current_phase":"refine",
                             "phase_state":"waiting","needs_operator_kind":"decision","needs_operator_count":1},
                            {"plan_id":"%5$s","title":"%9$s","current_phase":"refine",
                             "phase_state":"waiting","needs_operator_kind":"decision","needs_operator_count":2}],
                          "epics":[],"alongside_landings":[]}
                        """.formatted(PROJECT, PLAN_DONE, PLAN_FAILED, PLAN_ATTENTION, PLAN_ATTENTION_TWO,
                        "Done " + word(), "Failed " + word(), "Attention " + word(),
                        "Second " + word());

    private static final String SYSTEM = """
                        {"runtime":{"version":"0.9.1","build":"b","started_at":"today 08:14","uptime_seconds":60,
                                    "heap_used_bytes":1,"heap_max_bytes":2,"resident_memory_bytes":1,
                                    "machine_store_bytes":1,"disk_free_bytes":1,"measured_at":"13:40",
                                    "loopback_listener":"127.0.0.1:7420","network_listener":"192.168.1.20:7421",
                                    "paired_devices_count":0,"relays_behind_count":0,"upgrade_supported":false},
                          "work":{"plans_by_state":{},"epics_by_state":{},"tasks_running":0,"tasks_queued":0,
                                  "active_projects_count":0,"recovering_projects":[]},
                          "workers":[{"role":"%1$s","harness":"%2$s","model":"%3$s","state":"busy",
                                      "current_plan_title":"%4$s"}],
                          "jobs":{},
                          "models":[],
                          "cleanup":{"plans_count":0,"epics_count":0,"logs_count":0,"reports_count":0,
                                     "projects_count":0,"freed_bytes":0,"kept_for_good_count":0,
                                     "last_sweep_at":"today 03:00","next_check_at":"tomorrow 03:00"},
                          "window":"hour"}
                        """.formatted(WORKER_ROLE, WORKER_HARNESS, WORKER_MODEL, WORKER_PLAN);

    private static String word() {
        return Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
    }

    private static List<TuiSegment> cells(TuiRow row) {
        assertTrue(row.segments().size() >= 2, "the row carries its composed cells: " + row.id());
        return row.segments();
    }

    private static Style.@Nullable Role roleOf(List<TuiSegment> segments, String text) {
        for (var segment : segments) {
            if (segment.text().contains(text)) {
                return segment.role();
            }
        }
        throw new AssertionError("no cell carries " + text + ": " + segments);
    }

    private static String text(List<TuiSegment> segments) {
        var text = new StringBuilder();
        for (var segment : segments) {
            text.append(segment.text());
        }
        return text.toString();
    }

    private static int occurrences(String text, String part) {
        int count = 0;
        int index = text.indexOf(part);
        while (index >= 0) {
            count++;
            index = text.indexOf(part, index + part.length());
        }
        return count;
    }

    /**
     * Proves that the row's named cell carries exactly the literal text the design names under
     * {@code NO_COLOR}, and that the composed row draws that cell whole: the role adds colour or
     * weight, never a different text. The cell is taken by its kind, never by the text the assertion
     * expects, so a cell whose text, part order or drawn width changes fails the assertion.
     *
     * @param row      the composed row
     * @param kind     the kind of the cell the test names
     * @param expected the cell's whole literal text
     */
    private static void assertPlainCell(TuiRow row, RowLayout.Kind kind, String expected) {
        var layout = row.layout();
        assertNotNull(layout, "the row carries a layout: " + row.id());
        var cell = layout.cells().stream().filter(candidate -> candidate.kind() == kind).findFirst()
                            .orElseThrow(() -> new AssertionError("the row carries no " + kind + " cell: " + row.id()));
        var plain = plainOf(cell.segments());

        assertAll(
                            () -> assertEquals(expected, plain, "NO_COLOR keeps the " + kind + " cell's literal text"),
                            () -> assertTrue(plainOf(row.segments()).contains(expected),
                                                "the composed row draws the " + kind + " cell whole: "
                                                                    + plainOf(row.segments())));
    }

    private static String plainOf(List<TuiSegment> segments) {
        var off = Style.forEnvironment(true, Map.of("NO_COLOR", "1"));
        var text = new StringBuilder();
        for (var segment : segments) {
            var painted = segment.role() == null ? segment.text() : off.paint(segment.role(), segment.text());
            text.append(painted.replaceAll("\u001b\\[[0-9;]*m", ""));
        }
        return text.toString();
    }

    @Nested
    @DisplayName("the plan view draws the state by its state")
    class PlanView {

        private List<TuiRow> rows() throws Exception {
            var view = new PlanViewLevel(ProcessTree.fromJson(PLAN_TREE), null, PlanFacts.NONE, Clock.systemUTC(), false);
            view.expandAll(null);
            return view.rows("en");
        }

        @Test
        @DisplayName("a done, a failed and a waiting task carry DONE, DANGER and ATTENTION")
        void taskStates() throws Exception {
            var rows = rows();
            assertAll(
                                () -> assertEquals(Style.Role.DONE,
                                                    roleOf(cells(row(rows, "task:" + TASK_DONE)), "\u2713")),
                                () -> assertEquals(Style.Role.DANGER,
                                                    roleOf(cells(row(rows, "task:" + TASK_FAILED)), "\u2717")),
                                () -> assertEquals(Style.Role.ATTENTION,
                                                    roleOf(cells(row(rows, "task:" + TASK_WAITING)), "!")));
        }

        @Test
        @DisplayName("the done state cell keeps its whole text with the roles switched off")
        void plainTextUnchanged() throws Exception {
            assertPlainCell(row(rows(), "task:" + TASK_DONE), RowLayout.Kind.STATE, "\u2713");
        }
    }

    private static TuiRow row(List<TuiRow> rows, String id) {
        return rows.stream().filter(row -> id.equals(row.id())).findFirst().orElseThrow();
    }

    @Nested
    @DisplayName("the overview draws the need and the state")
    class Overview {

        private List<TuiRow> rows() throws Exception {
            return new ProjectWorkLevel(ProjectDetailResponse.fromJson(DETAIL), false).rows("en",
                                Clock.systemUTC(), false);
        }

        @Test
        @DisplayName("a done, a failed and an attention plan carry DONE, DANGER and ATTENTION")
        void planStates() throws Exception {
            var rows = rows();
            var attention = cells(row(rows, PLAN_ATTENTION));
            assertAll(
                                () -> assertEquals(Style.Role.DONE, roleOf(cells(row(rows, PLAN_DONE)), "done")),
                                () -> assertEquals(Style.Role.DANGER, roleOf(cells(row(rows, PLAN_FAILED)), "failed")),
                                () -> assertEquals(Style.Role.ATTENTION, roleOf(attention, "! decision")),
                                () -> assertEquals(Style.Role.ATTENTION, roleOf(attention, "waiting")));
        }

        @Test
        @DisplayName("the need cell carries one marker, whatever the count")
        void needMarkerIsSingle() throws Exception {
            var rows = rows();
            var one = cells(row(rows, PLAN_ATTENTION)).getFirst().text();
            var two = cells(row(rows, PLAN_ATTENTION_TWO)).getFirst().text();
            assertAll(
                                () -> assertTrue(one.startsWith("! ") && !one.startsWith("! ! "), one),
                                () -> assertTrue(two.startsWith("! ") && !two.startsWith("! ! "), two));
        }

        @Test
        @DisplayName("every plan row keeps the need column, with or without a marker")
        void needColumnIsReserved() throws Exception {
            var rows = rows();
            var withMarker = text(cells(row(rows, PLAN_ATTENTION)));
            var withoutMarker = text(cells(row(rows, PLAN_DONE)));
            assertAll(
                                () -> assertTrue(withMarker.contains("  plan  "), withMarker),
                                () -> assertFalse(withMarker.contains(Glyphs.COLLAPSED) || withMarker.contains(Glyphs.PLAN),
                                                    "a plan beside its word carries no sign: " + withMarker),
                                () -> assertEquals(withMarker.indexOf("  plan  "), withoutMarker.indexOf("  plan  "),
                                                    "the need cell is one column on every row: " + withMarker + " / "
                                                                        + withoutMarker));
        }

        @Test
        @DisplayName("the need cell keeps its whole text with the roles switched off")
        void plainTextUnchanged() throws Exception {
            assertPlainCell(row(rows(), PLAN_ATTENTION), RowLayout.Kind.NEED, "! decision");
        }
    }

    @Nested
    @DisplayName("the reports draw their id bold, their subject by its kind and their facts dim")
    class Reports {

        private static TuiRow reportRow() {
            return reportRow("en");
        }

        private static TuiRow reportRow(String locale) {
            return endedRow(locale, "de".equals(locale) ? "zusammengeführt (#214)" : "merged (#214)");
        }

        private static TuiRow endedRow(String locale, String wireOutcome) {
            var report = new ReportItem(REPORT_ID, new ReportFrom(PROJECT, null, REPORT_PLAN),
                                ReportKind.PLAN_ENDED,
                                MessageCatalogue.format(locale, "report.subject.plan_ended",
                                                    Map.of("plan", REPORT_PLAN, "outcome", wireOutcome)),
                                Map.of("plan", REPORT_PLAN, "outcome", wireOutcome), null,
                                Instant.parse("2026-10-20T12:00:00Z"),
                                Instant.parse("2026-10-20T12:00:00Z"), null, null, null, null);
            return new ReportsLevel(List.of(report), 1).rows(locale).stream()
                                .filter(row -> row.id().startsWith(ReportsLevel.REPORT_PREFIX))
                                .findFirst().orElseThrow();
        }

        @Test
        @DisplayName("the report's name is the bold id, its subject the ended outcome's role, its time the muted facts")
        void idAndSubjectRoles() {
            var row = cells(reportRow());
            assertAll(
                                () -> assertEquals(Style.Role.PLACE, roleOf(row, REPORT_PLAN)),
                                () -> assertEquals(Style.Role.DONE, roleOf(row, "ended: merged")),
                                () -> assertEquals(Style.Role.MUTED, row.getLast().role()));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', textBlock = """
                            en | merged (#214)             | ended: merged (#214)
                            de | zusammengeführt (#214)     | ist beendet: zusammengeführt (#214)
                            """)
        @DisplayName("an ended plan is named once, and its outcome follows the colon in its role")
        void endedPlanNamedOnce(String locale, String wireOutcome, String expectedSubject) {
            var row = endedRow(locale, wireOutcome);
            var subject = row.layout().cells().stream().filter(cell -> cell.kind() == RowLayout.Kind.TITLE)
                                .map(RowLayout.Cell::text).findFirst().orElseThrow();
            var drawn = text(cells(row));

            assertAll(
                                () -> assertEquals(expectedSubject, subject),
                                () -> assertEquals(Style.Role.DONE, roleOf(cells(row), expectedSubject)),
                                () -> assertEquals(1, occurrences(drawn, REPORT_PLAN), drawn));
        }

        @ParameterizedTest(name = "{0} {1}")
        @CsvSource(delimiter = '|', textBlock = """
                            en | merged (#214)         | DONE
                            en | aborted               | DANGER
                            en | no change             | NONE
                            de | zusammengeführt (#214) | DONE
                            de | abgebrochen           | DANGER
                            """)
        @DisplayName("the ended outcome takes the role its words name, in either language, and none where the ended row has none")
        void endedOutcomeRole(String locale, String wireOutcome, String expectedRole) {
            var row = endedRow(locale, wireOutcome);
            var subject = row.layout().cells().stream().filter(cell -> cell.kind() == RowLayout.Kind.TITLE)
                                .map(RowLayout.Cell::text).findFirst().orElseThrow();
            var expected = "NONE".equals(expectedRole) ? null : Style.Role.valueOf(expectedRole);

            assertEquals(expected, roleOf(cells(row), subject));
        }

        @Test
        @DisplayName("an ended epic takes the role of its end, the parameter the plan does not carry")
        void endedEpicRole() {
            var end = MessageCatalogue.format("de", "overview.ended.epic_end", Map.of("end", "cancelled"));
            var report = new ReportItem(REPORT_ID, new ReportFrom(PROJECT, "epic-1", null), ReportKind.EPIC_ENDED,
                                MessageCatalogue.format("de", "report.subject.epic_ended", Map.of("epic", "epic-1",
                                                    "end", end)),
                                Map.of("epic", "epic-1", "end", end), null,
                                Instant.parse("2026-10-20T12:00:00Z"),
                                Instant.parse("2026-10-20T12:00:00Z"), null, null, null, null);
            var row = new ReportsLevel(List.of(report), 1).rows("de").stream()
                                .filter(candidate -> candidate.id().startsWith(ReportsLevel.REPORT_PREFIX))
                                .findFirst().orElseThrow();

            assertAll(
                                () -> assertEquals(Style.Role.DANGER, roleOf(cells(row), end)),
                                () -> assertEquals(1, occurrences(text(cells(row)), "epic-1"), text(cells(row))));
        }

        @Test
        @DisplayName("the report's subject cell keeps its whole literal text with the roles switched off")
        void plainTextUnchanged() {
            assertPlainCell(reportRow(), RowLayout.Kind.TITLE, "ended: merged (#214)");
        }
    }

    @Nested
    @DisplayName("the system view draws its label and the worker's state")
    class System {

        @Test
        @DisplayName("a figure's label is bold and a busy worker's state is running")
        void labelAndState() throws Exception {
            var snapshot = SystemSnapshot.fromJson(SYSTEM);
            var level = new SystemLevel(snapshot, SystemWindow.HOUR, null, null);
            var figure = row(level.rows("en"), SystemLevel.ROW_RUNTIME);
            var worker = level.rows("en", SystemLevel.Section.WORKERS).getFirst();
            assertAll(
                                () -> assertEquals(Style.Role.PLACE, roleOf(cells(figure), "Runtime")),
                                () -> assertEquals(Style.Role.RUNNING, roleOf(cells(worker), "busy")));
        }

        @Test
        @DisplayName("the worker's state cell keeps its whole text with the roles switched off")
        void plainTextUnchanged() throws Exception {
            var level = new SystemLevel(SystemSnapshot.fromJson(SYSTEM), SystemWindow.HOUR, null, null);
            var worker = level.rows("en", SystemLevel.Section.WORKERS).getFirst();
            assertPlainCell(worker, RowLayout.Kind.STATE, "busy");
        }
    }

    @Nested
    @DisplayName("the projects explorer draws the need")
    class Explorer {

        private TuiRow projectRow() {
            var project = new EnrolledProject(PROJECT, PROJECT, null, ProjectReadiness.READY, null, 2, 3, 1,
                                Instant.parse("2026-10-20T12:00:00Z"), true, false, null);
            var rows = new ProjectsExplorerLevel(new ProjectExplorer(List.of(project), List.of(), List.of(),
                                List.of()), false).rows("en",
                                Clock.fixed(Instant.parse("2026-10-20T12:02:00Z"), ZoneOffset.UTC));
            return rows.stream().filter(candidate -> candidate.id().contains(":fav:" + PROJECT)).findFirst()
                                .orElseThrow();
        }

        @Test
        @DisplayName("a project that needs the operator names the need first among its facts, and only the need words take the attention role")
        void needNamedInWords() {
            var segments = cells(projectRow());
            assertAll(
                                () -> assertEquals(Style.Role.ATTENTION, roleOf(segments, "needs you: 2")),
                                () -> assertEquals(Style.Role.DONE, roleOf(segments, "ready")),
                                () -> assertEquals(Style.Role.MUTED, roleOf(segments, "3 plans")),
                                () -> assertEquals(Style.Role.MUTED, roleOf(segments, "2 min ago")));
        }

        @Test
        @DisplayName("the facts cell keeps its whole text with the roles switched off")
        void plainTextUnchanged() {
            assertPlainCell(projectRow(), RowLayout.Kind.FACTS,
                                "needs you: 2 \u00b7 ready \u00b7 3 plans \u00b7 1 epic \u00b7 2 min ago");
        }
    }

    @Nested
    @DisplayName("the printed process tree paints its state cell")
    class PrintedTree {

        @Test
        @DisplayName("done, failed and an operator wait colour their leading glyph and leave the text plain")
        void stateRoles() {
            var style = Style.enabled();
            assertAll(
                                () -> assertEquals("\u001b[32m\u2713\u001b[0m done",
                                                    style.paint(OperatorStyle.stateRole("done"), "\u2713 done")),
                                () -> assertEquals("\u001b[31m\u2717\u001b[0m failed",
                                                    style.paint(OperatorStyle.stateRole("failed"), "\u2717 failed")),
                                () -> assertEquals("\u001b[33m!\u001b[0m waiting",
                                                    style.paint(OperatorStyle.stateRole("waiting_for_operator"),
                                                                        "! waiting")),
                                () -> assertEquals("done",
                                                    style.paint(OperatorStyle.stateRole("done"), "done")),
                                () -> assertEquals(Style.Role.DONE, OperatorStyle.stateRole("done")),
                                () -> assertEquals(Style.Role.DANGER, OperatorStyle.stateRole("failed")),
                                () -> assertEquals(Style.Role.ATTENTION,
                                                    OperatorStyle.stateRole("waiting_for_operator")));
        }

        @Test
        @DisplayName("NO_COLOR leaves the printed state glyph and word plain")
        void plainUnderNoColor() {
            var off = Style.forEnvironment(true, Map.of("NO_COLOR", "1"));
            assertEquals("\u2713 done", off.paint(OperatorStyle.stateRole("done"), "\u2713 done"));
        }
    }
}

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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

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
import de.planmarshall.operator.planview.PlanViewLevel;
import de.planmarshall.operator.projects.ProjectsExplorerLevel;
import de.planmarshall.operator.reports.ReportsLevel;
import de.planmarshall.operator.system.SystemView;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The role of every cell the shared grid draws (D3): the state glyph by its state, the need, and the
 * facts dim. The rows are composed at the grid's width, and the visible text is proved identical to
 * the text {@code NO_COLOR} produces — the roles add colour, never a different text.
 */
@DisplayName("the row roles of the shared column grid")
class RowLayoutRolesTest {

    private static final int GRID_COLUMNS = 120;

    private static final String PLAN_TREE = """
                        {"plan_id":"p","title":"P","project":{"project_id":"x","display_name":"x"},
                          "current_phase":"execute","phase_state":"running",
                          "nodes":[
                            {"node_id":"ex","title":"phase execute","kind":"phase","state":"running",
                             "leaf_tasks":[
                               {"task_id":"T1","role":"implement","harness":"h","model":"m","attempt":1,
                                "status":"done","outcome":"success"},
                               {"task_id":"T2","role":"implement","harness":"h","model":"m","attempt":1,
                                "status":"failed","outcome":"failure"},
                               {"task_id":"T3","role":"implement","harness":"h","model":"m","attempt":1,
                                "status":"waiting"}]}],
                          "current_position_path":["ex","T1"]}
                        """;

    private static final String DETAIL = """
                        {"project_id":"x","display_name":"x",
                          "plans":[
                            {"plan_id":"done","title":"Done work","current_phase":"execute","phase_state":"done"},
                            {"plan_id":"failed","title":"Failed work","current_phase":"execute","phase_state":"failed"},
                            {"plan_id":"attention","title":"Attention work","current_phase":"refine",
                             "phase_state":"waiting","needs_operator_kind":"decision","needs_operator_count":1}],
                          "epics":[],"alongside_landings":[]}
                        """;

    private static final String SYSTEM = """
                        {"runtime":{"version":"0.9.1","build":"b","started_at":"today 08:14","uptime_seconds":60,
                                    "heap_used_bytes":1,"heap_max_bytes":2,"resident_memory_bytes":1,
                                    "machine_store_bytes":1,"disk_free_bytes":1,"measured_at":"13:40",
                                    "loopback_listener":"127.0.0.1:7420","network_listener":"192.168.1.20:7421",
                                    "paired_devices_count":0,"relays_behind_count":0,"upgrade_supported":false},
                          "work":{"plans_by_state":{},"epics_by_state":{},"tasks_running":0,"tasks_queued":0,
                                  "active_projects_count":0,"recovering_projects":[]},
                          "workers":[{"role":"planner","harness":"claude","model":"opus","state":"busy",
                                      "current_plan_title":"fix-relay"}],
                          "jobs":{},
                          "models":[],
                          "cleanup":{"plans_count":0,"epics_count":0,"logs_count":0,"reports_count":0,
                                     "projects_count":0,"freed_bytes":0,"kept_for_good_count":0,
                                     "last_sweep_at":"today 03:00","next_check_at":"tomorrow 03:00"},
                          "window":"hour"}
                        """;

    private static List<TuiSegment> drawn(TuiRow row) {
        assertNotNull(row.layout(), "the row follows the grid: " + row.id());
        return row.layout().compose(GRID_COLUMNS - 3, true);
    }

    private static Style.@Nullable Role roleOf(List<TuiSegment> segments, String text) {
        for (var segment : segments) {
            if (segment.text().contains(text)) {
                return segment.role();
            }
        }
        throw new AssertionError("no cell carries " + text + ": " + segments);
    }

    /**
     * @param segments the drawn cells
     * @return the text the terminal shows, with the roles switched on and off; both must be equal
     */
    private static void assertPlainTextUnchanged(List<TuiSegment> segments) {
        var on = Style.enabled();
        var off = Style.forEnvironment(true, Map.of("NO_COLOR", "1"));
        var coloured = new StringBuilder();
        var plain = new StringBuilder();
        for (var segment : segments) {
            var role = segment.role();
            coloured.append(role == null ? segment.text() : on.paint(role, segment.text()));
            plain.append(role == null ? segment.text() : off.paint(role, segment.text()));
        }
        var sgr = "\u001b\\[[0-9;]*m";
        assertEquals(plain.toString().replaceAll(sgr, ""), coloured.toString().replaceAll(sgr, ""));
    }

    @Nested
    @DisplayName("the plan view draws the state by its state")
    class PlanView {

        private List<TuiRow> rows() throws Exception {
            return new PlanViewLevel(ProcessTree.fromJson(PLAN_TREE)).rows("en");
        }

        @Test
        @DisplayName("a done, a failed and a waiting task carry DONE, DANGER and ATTENTION")
        void taskStates() throws Exception {
            var rows = rows();
            assertAll(
                                () -> assertEquals(Style.Role.DONE, drawn(row(rows, "task:T1")).getFirst().role()),
                                () -> assertEquals(Style.Role.DANGER, drawn(row(rows, "task:T2")).getFirst().role()),
                                () -> assertEquals(Style.Role.ATTENTION, drawn(row(rows, "task:T3")).getFirst().role()));
        }

        @Test
        @DisplayName("the plain text of the rows is the same with the roles switched off")
        void plainTextUnchanged() throws Exception {
            for (var row : rows()) {
                if (row.layout() != null) {
                    assertPlainTextUnchanged(drawn(row));
                }
            }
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
                                java.time.Clock.systemUTC(), false);
        }

        @Test
        @DisplayName("a done, a failed and an attention plan carry DONE, DANGER and ATTENTION")
        void planStates() throws Exception {
            var rows = rows();
            var attention = drawn(row(rows, "attention"));
            assertAll(
                                () -> assertEquals(Style.Role.DONE, roleOf(drawn(row(rows, "done")), "done")),
                                () -> assertEquals(Style.Role.DANGER, roleOf(drawn(row(rows, "failed")), "failed")),
                                () -> assertEquals(Style.Role.ATTENTION, roleOf(attention, "decision")),
                                () -> assertEquals(Style.Role.ATTENTION, roleOf(attention, "waiting")));
        }

        @Test
        @DisplayName("the plain text of the rows is the same with the roles switched off")
        void plainTextUnchanged() throws Exception {
            for (var row : rows()) {
                if (row.layout() != null) {
                    assertPlainTextUnchanged(drawn(row));
                }
            }
        }
    }

    @Nested
    @DisplayName("the reports draw their facts dim")
    class Reports {

        private TuiRow reportRow() {
            var report = new ReportItem("rep-1", new ReportFrom("x", null, "fix-relay"), ReportKind.PLAN_ENDED,
                                "fix-relay ended", Map.of(), null,
                                java.time.Instant.parse("2026-10-20T12:00:00Z"),
                                java.time.Instant.parse("2026-10-20T12:00:00Z"), null, null, null, null);
            return new ReportsLevel(List.of(report), 1).rows("en").stream()
                                .filter(row -> row.id().startsWith(ReportsLevel.REPORT_PREFIX))
                                .findFirst().orElseThrow();
        }

        @Test
        @DisplayName("a report's time is the muted facts cell")
        void factsRole() {
            assertEquals(Style.Role.MUTED, drawn(reportRow()).getLast().role());
        }

        @Test
        @DisplayName("the plain text of the row is the same with the roles switched off")
        void plainTextUnchanged() {
            assertPlainTextUnchanged(drawn(reportRow()));
        }
    }

    @Nested
    @DisplayName("the system view draws its label and the worker's state")
    class System {

        @Test
        @DisplayName("a figure's label is bold and a busy worker's state is running")
        void labelAndState() throws Exception {
            var snapshot = SystemSnapshot.fromJson(SYSTEM);
            var figure = SystemView.root(snapshot, "en", SystemWindow.HOUR, null).getFirst();
            var worker = SystemView.workerLayout("en", snapshot.workers().getFirst());
            assertAll(
                                () -> assertEquals(Style.Role.PLACE,
                                                    roleOf(SystemView.figureLayout(figure).compose(117, true),
                                                                        figure.label())),
                                () -> assertEquals(Style.Role.RUNNING,
                                                    roleOf(worker.compose(117, true), "busy")));
        }

        @Test
        @DisplayName("the plain text of the figures is the same with the roles switched off")
        void plainTextUnchanged() throws Exception {
            var snapshot = SystemSnapshot.fromJson(SYSTEM);
            for (var figure : SystemView.root(snapshot, "en", SystemWindow.HOUR, null)) {
                assertPlainTextUnchanged(SystemView.figureLayout(figure).compose(117, true));
            }
        }
    }

    @Nested
    @DisplayName("the projects explorer draws the need")
    class Explorer {

        @Test
        @DisplayName("a project that needs the operator carries an attention need cell")
        void needRole() {
            var project = new EnrolledProject("x", "x", null, ProjectReadiness.READY, null, 2, 0, 0,
                                java.time.Instant.parse("2026-10-20T12:00:00Z"), true, false);
            var rows = new ProjectsExplorerLevel(new ProjectExplorer(List.of(project), List.of(), List.of(),
                                List.of()), false).rows("en", java.time.Clock.systemUTC());
            var row = rows.stream().filter(candidate -> candidate.id().contains(":fav:x")).findFirst().orElseThrow();
            assertEquals(Style.Role.ATTENTION, drawn(row).getFirst().role());
        }

        @Test
        @DisplayName("the plain text of the row is the same with the roles switched off")
        void plainTextUnchanged() {
            var project = new EnrolledProject("x", "x", null, ProjectReadiness.READY, null, 2, 0, 0,
                                java.time.Instant.parse("2026-10-20T12:00:00Z"), true, false);
            var rows = new ProjectsExplorerLevel(new ProjectExplorer(List.of(project), List.of(), List.of(),
                                List.of()), false).rows("en", java.time.Clock.systemUTC());
            assertPlainTextUnchanged(drawn(rows.stream()
                                .filter(candidate -> candidate.id().contains(":fav:x")).findFirst().orElseThrow()));
        }
    }

    @Nested
    @DisplayName("the printed process tree paints its state cell")
    class PrintedTree {

        @Test
        @DisplayName("done, failed and an operator wait carry the done, danger and attention colour")
        void stateRoles() {
            var style = Style.enabled();
            assertAll(
                                () -> assertTrue(style.paint(OperatorStyle.stateRole("done"), "done")
                                                    .contains("\u001b[32m")),
                                () -> assertTrue(style.paint(OperatorStyle.stateRole("failed"), "failed")
                                                    .contains("\u001b[31m")),
                                () -> assertTrue(style.paint(OperatorStyle.stateRole("waiting_for_operator"),
                                                    "waiting").contains("\u001b[33m")),
                                () -> assertEquals(Style.Role.DONE, OperatorStyle.stateRole("done")),
                                () -> assertEquals(Style.Role.DANGER, OperatorStyle.stateRole("failed")),
                                () -> assertEquals(Style.Role.ATTENTION,
                                                    OperatorStyle.stateRole("waiting_for_operator")));
        }
    }
}

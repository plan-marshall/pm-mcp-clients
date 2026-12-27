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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.ConsoleNoticeBuffer;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.OverviewStateStore;
import de.planmarshall.operator.epicview.EpicViewLevel;
import de.planmarshall.operator.tui.TuiKeyAction;
import de.planmarshall.operator.tui.TuiKeyRegistry;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiScreenDriver;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * PLAN-22 D5: keys on every level (TE-104), open never toggles (TE-108), the worker's activity
 * Enter and footer rule (TE-115) and the plan view's actions menu below the header (TE-120).
 */
@DisplayName("KeysOnEveryLevelTest")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class KeysOnEveryLevelTest {

    private static final Clock CLOCK = Clock.fixed(
                        Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);
    private static final String PROJECT = "proj-1";
    private static final String PLAN = "plan-1";
    private static final String EPIC = "epic-1";
    private static final String LONG_TEXT = "Should the relay keep the legacy v1 token format for migration clients during the transition?";

    @TempDir
    Path tempDir;

    private final Map<String, String> bodyOf = new ConcurrentHashMap<>();
    private RuntimeFixture fixture;
    private OverviewFullScreenApp app;
    private TuiScreenDriver.KeyHandler keys;
    private VirtualScreenTerminal virtual;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        fixture.writeToken("test-token");
        bodyOf.put("/api/v1/projects", "{\"projects\":[{\"project_id\":\"" + PROJECT
                            + "\",\"display_name\":\"Project One\",\"active_plans_count\":1,\"active_epics_count\":1,"
                            + "\"needs_operator_count\":0,\"setup_needs_operator\":false}]}");
        bodyOf.put("/api/v1/projects/" + PROJECT, detail());
        bodyOf.put("/api/v1/projects/" + PROJECT + "/ended?page=1",
                            "{\"project_id\":\"" + PROJECT + "\",\"page\":1,\"total_pages\":1,"
                                                + "\"has_newer\":false,\"has_older\":false,\"items\":[]}");
        bodyOf.put("/api/v1/machine/needs-operator", needs(decision("Q-1"), epicNeed()));
        bodyOf.put("/api/v1/reports", "{\"unread_count\":0,\"items\":[]}");
        bodyOf.put("/api/v1/plans/" + PLAN + "/process", process(PLAN));
        bodyOf.put("/api/v1/plans/" + PLAN + "/tasks/TASK-003/activity", activity());
        bodyOf.put("/api/v1/epics/" + EPIC, epic());
        fixture.start(this::handle);
    }

    @AfterEach
    void tearDown() throws IOException {
        if (virtual != null) {
            virtual.close();
        }
        fixture.close();
    }

    private void handle(FakeRuntimeServer.Request request, FakeRuntimeServer.Response response) throws IOException {
        var body = bodyOf.get(request.target());
        if (body != null) {
            response.json(200, body);
        } else {
            response.send(404, null, "{\"error\":\"not_found\"}");
        }
    }

    private static String detail() {
        return "{\"project_id\":\"" + PROJECT + "\",\"display_name\":\"Project One\",\"plans\":[{\"plan_id\":\""
                            + PLAN + "\",\"title\":\"Plan One\",\"current_phase\":\"execute\","
                            + "\"phase_state\":\"running\",\"epic_id\":\"" + EPIC + "\"}],"
                            + "\"epics\":[{\"epic_id\":\"" + EPIC + "\",\"title\":\"Epic One\"}],"
                            + "\"alongside_landings\":[]}";
    }

    private static String process(String planId) {
        return """
                            {"plan_id":"%s","title":"Plan One",
                             "project":{"project_id":"%s","display_name":"Project One"},
                             "epic":{"epic_id":"%s","title":"Epic One"},
                             "current_phase":"execute","phase_state":"running","duration_seconds":60,
                             "nodes":[
                               {"node_id":"execute","title":"phase execute","kind":"phase","state":"running",
                                "sub_nodes":[
                                  {"node_id":"execute.work","title":"execute.work","kind":"tasks","state":"running",
                                   "leaf_tasks":[
                                     {"task_id":"TASK-003","role":"implement","harness":"claude","model":"sonnet",
                                      "attempt":1,"status":"running","duration_seconds":60,"tokens_so_far":100}]}]}],
                             "current_position_path":["execute","execute.work","TASK-003"]}
                            """.formatted(planId, PROJECT, EPIC);
    }

    private static String activity() {
        return """
                            {"task_id":"TASK-003","role":"implement","harness":"claude","model":"sonnet",
                             "attempt":1,"duration_seconds":60,"tokens_so_far":100,
                             "entries":[
                               {"format_version":1,"seq":1,"attempt":1,"source":"harness","kind":"text",
                                "at":"2026-10-20T14:02:11Z","text":"Reading the transport."},
                               {"format_version":1,"seq":2,"attempt":1,"source":"harness","kind":"tool_call",
                                "at":"2026-10-20T14:02:20Z","tool":{"name":"read","target":"Transport.java"}},
                               {"format_version":1,"seq":3,"attempt":1,"source":"harness","kind":"text",
                                "at":"2026-10-20T14:03:41Z","text":"%s"}]}
                            """.formatted(LONG_TEXT);
    }

    private static String epic() {
        return """
                            {"epic_id":"%s","project_id":"%s","display_name":"Epic One","state":"running",
                             "auto_start":true,"overlap_max_files":0,"scope":1,"running":1,
                             "workstreams":[{"id":"WS-1","name":"One","open":%s,
                               "rows":[{"plan_id":"%s","title":"Plan One","status":"running"}]}],
                             "sources":[],"landings":0,"events":[],
                             "findings":{"new":0,"open":0,"kept":0},
                             "watches":{"new":0,"open":0,"kept":0}}
                            """.formatted(EPIC, PROJECT, "true", PLAN);
    }

    private static String decision(String id) {
        return "{\"kind\":\"decision\",\"link\":\"/api/v1/plans/fix-relay/decisions/" + id
                            + "\",\"project\":{\"id\":\"" + PROJECT + "\",\"title\":\"Project One\"},"
                            + "\"plan\":{\"id\":\"" + PLAN + "\",\"title\":\"Plan One\"},"
                            + "\"since\":\"2026-10-20T11:00:00Z\",\"blocks\":\"plan\"}";
    }

    private static String epicNeed() {
        return "{\"kind\":\"findings\",\"epic\":{\"id\":\"" + EPIC + "\",\"title\":\"Epic One\"},"
                            + "\"project\":{\"id\":\"" + PROJECT + "\",\"title\":\"Project One\"},"
                            + "\"since\":\"2026-10-20T10:00:00Z\",\"blocks\":\"epic\"}";
    }

    private static String needs(String... items) {
        return "{\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,\"total\":" + items.length
                            + ",\"items\":[" + String.join(",", items) + "]}";
    }

    private void open(int columns, int rows, OverviewFullScreenApp.InitialSelection selection) throws IOException {
        virtual = VirtualScreenTerminal.create(columns, rows);
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                            virtual::terminal, null);
        app = new OverviewFullScreenApp(context, virtual.terminal(), selection, CLOCK,
                            new OverviewStateStore(context.stateDirectory()), new ConsoleNoticeBuffer());
        app.loadInitialData(context.runtime(false));
        keys = app.keyHandler();
    }

    private void openOverview() throws IOException {
        open(120, 30, OverviewFullScreenApp.InitialSelection.DEFAULT);
    }

    private String rowOf(String text) {
        return app.stack().visibleRows().stream().filter(row -> row.line().contains(text)).map(TuiRow::id)
                            .findFirst().orElseThrow(() -> new AssertionError("no row names " + text + ": "
                            + app.stack().visibleRows()));
    }

    private List<String> rowIds() {
        return app.stack().rows().stream().map(TuiRow::id).toList();
    }

    private String rendered(int columns) {
        return String.join("\n", new TuiLayout("en").render(app.buildScreen(), columns, 24).stream()
                            .map(Object::toString).toList());
    }

    private static String compact(String text) {
        return text.replaceAll("\\s+", "");
    }

    @Test
    @DisplayName("every level binds Enter, → and l to OPEN, never to the fold toggle")
    void everyLevelBindsOpenToEnterRightAndL() {
        var failures = new ArrayList<String>();
        for (var kind : TuiLevel.Kind.values()) {
            for (var trigger : List.of("\r", "\n", "→", "l")) {
                var bindings = TuiKeyRegistry.bindings(kind);
                if (bindings.stream().noneMatch(binding -> binding.trigger().equals(trigger)
                                    && binding.action() == TuiKeyAction.OPEN)) {
                    failures.add(kind + " does not bind " + trigger + " to OPEN");
                }
                if (bindings.stream().anyMatch(binding -> binding.trigger().equals(trigger)
                                    && binding.action() == TuiKeyAction.TOGGLE_FOLD)) {
                    failures.add(kind + " binds " + trigger + " to TOGGLE_FOLD");
                }
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    @DisplayName("every level binds E, R, S and r")
    void everyLevelBindsEndedReportsSystemAndReloadOrRunningWork() {
        var failures = new ArrayList<String>();
        for (var kind : TuiLevel.Kind.values()) {
            for (var trigger : List.of("E", "R", "S", "r")) {
                if (TuiKeyRegistry.bindings(kind).stream()
                                    .noneMatch(binding -> binding.trigger().equals(trigger))) {
                    failures.add(kind + " has no " + trigger);
                }
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
        assertTrue(TuiKeyRegistry.bindings(TuiLevel.Kind.PROJECTS).stream()
                            .anyMatch(binding -> "r".equals(binding.trigger())
                                                && binding.action() == TuiKeyAction.RUNNING_WORK));
        assertTrue(TuiKeyRegistry.bindings(TuiLevel.Kind.EPIC).stream()
                            .anyMatch(binding -> "r".equals(binding.trigger())
                                                && binding.action() == TuiKeyAction.RELOAD));
    }

    @Test
    @DisplayName("R, S and r work on the explorer")
    void explorerHandlesItsViewKeys() throws Exception {
        open(120, 30, OverviewFullScreenApp.InitialSelection.explorerRoot());
        assertEquals(TuiLevel.Kind.PROJECTS, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.REPORTS));
        assertEquals(TuiLevel.Kind.REPORTS, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertEquals(TuiLevel.Kind.PROJECTS, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.SYSTEM));
        assertEquals(TuiLevel.Kind.SYSTEM, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.BACK));
        app.stack().select(rowOf(PROJECT));
        assertTrue(keys.handle(TuiKeyAction.RUNNING_WORK));
        assertAll(
                            () -> assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind()),
                            () -> assertEquals(PROJECT, app.stack().level().id())
        );
    }

    @Test
    @DisplayName("E, R, S and r work on the epic level")
    void epicHandlesItsViewKeys() throws Exception {
        openOverview();
        app.stack().select(rowOf("Epic One"));
        assertTrue(keys.handle(TuiKeyAction.OPEN_OBJECT));
        assertEquals(TuiLevel.Kind.EPIC, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.REPORTS));
        assertEquals(TuiLevel.Kind.REPORTS, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertTrue(keys.handle(TuiKeyAction.SYSTEM));
        assertEquals(TuiLevel.Kind.SYSTEM, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertEquals(TuiLevel.Kind.EPIC, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.ENDED));
        assertEquals(TuiLevel.Kind.ENDED, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertEquals(TuiLevel.Kind.EPIC, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.RELOAD));
        assertEquals(TuiLevel.Kind.EPIC, app.stack().level().kind());
    }

    @Test
    @DisplayName("Enter, → and l open and never toggle on the overview, the plan and the epic level; Space folds")
    void openNeverTogglesAndSpaceFolds() throws Exception {
        openOverview();
        var group = ProjectsOverviewLevel.groupRowId(OverviewGroup.DECIDE);
        var item = ProjectsOverviewLevel.rowIdOf(
                            NeedsOperatorPage.fromJson(needs(decision("Q-1"),
                                                epicNeed())).items().getFirst());
        app.stack().select(group);
        assertTrue(keys.handle(TuiKeyAction.OPEN));
        assertTrue(rowIds().contains(item), rowIds().toString());
        assertTrue(keys.handle(TuiKeyAction.OPEN));
        assertTrue(rowIds().contains(item), "Enter never folds an unfolded group: " + rowIds());
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertTrue(rowIds().contains(item), "back never folds: " + rowIds());

        virtual.close();
        virtual = null;
        open(120, 30, OverviewFullScreenApp.InitialSelection.plan(PLAN));
        var node = "node:execute.work";
        assertTrue(rowIds().contains("task:TASK-003"), rowIds().toString());
        app.stack().select(node);
        assertTrue(keys.handle(TuiKeyAction.OPEN));
        assertTrue(rowIds().contains("task:TASK-003"), "Enter never folds an open node: " + rowIds());
        assertTrue(keys.handle(TuiKeyAction.TOGGLE_FOLD));
        assertFalse(rowIds().contains("task:TASK-003"), "Space folds the node: " + rowIds());
        assertTrue(keys.handle(TuiKeyAction.TOGGLE_FOLD));
        assertTrue(rowIds().contains("task:TASK-003"), "Space unfolds the node: " + rowIds());

        virtual.close();
        virtual = null;
        openOverview();
        app.stack().select(rowOf("Epic One"));
        assertTrue(keys.handle(TuiKeyAction.OPEN_OBJECT));
        assertEquals(TuiLevel.Kind.EPIC, app.stack().level().kind());
        var workstream = EpicViewLevel.WORKSTREAM_PREFIX + "WS-1";
        var planRow = EpicViewLevel.PLAN_PREFIX + PLAN;
        app.stack().select(workstream);
        assertTrue(rowIds().contains(planRow), rowIds().toString());
        assertTrue(keys.handle(TuiKeyAction.OPEN));
        assertTrue(rowIds().contains(planRow), "Enter never folds an open workstream: " + rowIds());
        assertTrue(keys.handle(TuiKeyAction.TOGGLE_FOLD));
        assertFalse(rowIds().contains(planRow), "Space folds the workstream: " + rowIds());
        assertTrue(keys.handle(TuiKeyAction.TOGGLE_FOLD));
        assertTrue(rowIds().contains(planRow), "Space unfolds the workstream: " + rowIds());
    }

    @Test
    @DisplayName("on the worker's activity Enter opens an entry, the footer offers Enter open only on an entry, and a long entry is readable in full")
    void activityEnterOpensAnEntryAndFooterOffersOpenOnlyThen() throws Exception {
        open(80, 30, OverviewFullScreenApp.InitialSelection.plan(PLAN));
        app.stack().select(rowOf("TASK-003"));
        assertTrue(keys.handle(TuiKeyAction.OPEN));
        assertEquals(TuiLevel.Kind.PLAN_ACTIVITY, app.stack().level().kind());

        var entryId = app.stack().selected().id();
        assertTrue(entryId.startsWith("activity:entry:"), entryId);
        var footerOnEntry = new TuiLayout("en").render(app.buildScreen(), 80, 24).getLast().toString();
        assertTrue(footerOnEntry.contains("Enter open"), footerOnEntry);

        assertTrue(keys.handle(TuiKeyAction.OPEN));
        var opened = rendered(80);
        assertTrue(compact(opened).contains(compact(LONG_TEXT)),
                            "the entry is not readable in full:\n" + opened);

        app.stack().select("activity:subheader");
        var footerOnHead = new TuiLayout("en").render(app.buildScreen(), 80, 24).getLast().toString();
        assertFalse(footerOnHead.contains("Enter open"), "the footer offers Enter open on the head: " + footerOnHead);
    }

}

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
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.ConsoleNoticeBuffer;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.OverviewStateStore;
import de.planmarshall.operator.tui.Glyphs;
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
 * Deliverable 1 of PLAN-22: {@code Esc}, {@code ←} and {@code h} go one level back on every
 * level, never close a node and never fold a group; on the overview root they do nothing and the
 * overlay lists none of them; no footer says close.
 */
@DisplayName("BackKeyContractTest")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class BackKeyContractTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);
    private static final String ESC = "\u001b";
    private static final String LEFT = Glyphs.ARROW_LEFT;
    private static final String PROJECT = "proj-1";
    private static final String PLAN = "plan-1";
    private static final String EPIC = "epic-1";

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
                            + "\",\"display_name\":\"Project One\",\"active_plans_count\":1,\"active_epics_count\":0,"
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
                             "entries":[{"format_version":1,"seq":1,"attempt":1,"source":"harness","kind":"text",
                               "at":"2026-10-20T14:02:11Z","text":"wrote a line"}]}
                            """;
    }

    private static String epic() {
        return "{\"epic_id\":\"" + EPIC + "\",\"project_id\":\"" + PROJECT + "\",\"display_name\":\"Epic One\","
                            + "\"state\":\"running\",\"auto_start\":true,\"overlap_max_files\":0,\"scope\":1,"
                            + "\"running\":0,\"workstreams\":[],\"sources\":[],\"landings\":0,\"events\":[],"
                            + "\"findings\":{\"new\":0,\"open\":0,\"kept\":0},"
                            + "\"watches\":{\"new\":0,\"open\":0,\"kept\":0}}";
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

    private void openOverview(int columns, int rows) throws IOException {
        open(columns, rows, OverviewFullScreenApp.InitialSelection.DEFAULT);
    }

    private String rowOf(String text) {
        return app.stack().visibleRows().stream().filter(row -> row.line().contains(text)).map(TuiRow::id)
                            .findFirst().orElseThrow(() -> new AssertionError("no row names " + text + ": "
                            + app.stack().visibleRows()));
    }

    private String footerAt(int columns) {
        return new TuiLayout("en").render(app.buildScreen(), columns, 24).getLast().toString();
    }

    @Test
    @DisplayName("every level binds Esc, ← and h to BACK, never to CLOSE or the fold toggle")
    void registryBindsBackOnEveryLevel() {
        var failures = new ArrayList<String>();
        for (var kind : TuiLevel.Kind.values()) {
            for (var trigger : List.of(ESC, LEFT, "h")) {
                var binding = TuiKeyRegistry.bindings(kind).stream()
                                    .filter(candidate -> candidate.trigger().equals(trigger))
                                    .findFirst().orElse(null);
                if (binding == null || binding.action() != TuiKeyAction.BACK) {
                    failures.add(kind + " " + trigger + " -> " + (binding == null ? "unbound"
                                        : binding.action()));
                }
            }
        }
        assertTrue(failures.isEmpty(), "back keys: " + failures);
    }

    @Test
    @DisplayName("no footer of any level says close in English or German")
    void noFooterSaysClose() {
        var failures = new ArrayList<String>();
        for (var kind : TuiLevel.Kind.values()) {
            for (var locale : List.of("en", "de")) {
                for (var columns : List.of(80, 120, 200)) {
                    var footer = TuiKeyRegistry.footer(kind, locale, 7, columns - 1);
                    var lower = footer.toLowerCase(Locale.ROOT);
                    if (lower.contains("close") || lower.contains("schlie")) {
                        failures.add(kind + " " + locale + " " + columns + ": " + footer);
                    }
                }
            }
        }
        assertTrue(failures.isEmpty(), "footers naming close: " + failures);
    }

    @Test
    @DisplayName("the plan and epic footers shown by the view never say close")
    void planAndEpicFootersNeverSayClose() throws Exception {
        openOverview(120, 30);
        app.stack().select(rowOf("Plan One"));
        assertTrue(keys.handle(TuiKeyAction.OPEN_OBJECT));
        assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind());
        var planFooter = footerAt(120);
        keys.handle(TuiKeyAction.BACK);
        app.stack().select(rowOf("Epic One"));
        assertTrue(keys.handle(TuiKeyAction.OPEN_OBJECT));
        assertEquals(TuiLevel.Kind.EPIC, app.stack().level().kind());
        var epicFooter = footerAt(120);
        assertAll(
                            () -> assertFalse(planFooter.toLowerCase().contains("close"), planFooter),
                            () -> assertFalse(epicFooter.toLowerCase().contains("close"), epicFooter)
        );
    }

    @Test
    @DisplayName("on the overview root ← and h do nothing and the overlay does not list Esc ← h")
    void overviewRootBackDoesNothingAndOverlayOmitsIt() throws Exception {
        openOverview(80, 24);
        app.stack().select(ProjectsOverviewLevel.groupRowId(OverviewGroup.DECIDE));
        var before = app.stack().rows().stream().map(TuiRow::id).toList();

        assertAll(
                            () -> assertTrue(keys.handle(TuiKeyAction.BACK)),
                            () -> assertEquals(1, app.stack().depth()),
                            () -> assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind()),
                            () -> assertEquals(before, app.stack().rows().stream().map(TuiRow::id).toList(),
                                                "back on the overview root must not fold or move")
        );
        keys.handle(TuiKeyAction.HELP);
        for (var locale : List.of("en", "de")) {
            var help = String.join("\n", TuiKeyRegistry.helpGroups(TuiLevel.Kind.OVERVIEW, locale));
            assertFalse(Pattern.compile("(?<!\\S)Esc(?!\\S)").matcher(help).find(),
                                locale + " overlay lists Esc on the root:\n" + help);
            assertFalse(help.contains(LEFT), locale + " overlay lists ← on the root:\n" + help);
            assertFalse(Pattern.compile("(?<!\\S)h(?!\\S)").matcher(help).find(),
                                locale + " overlay lists h on the root:\n" + help);
        }
    }

    @Test
    @DisplayName("on the plans root ← changes nothing and Esc too as PLAN-21 left it")
    void plansRootBackChangesNothing() throws Exception {
        openOverview(120, 30);
        var before = app.stack().rows().stream().map(TuiRow::id).toList();
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertAll(
                            () -> assertEquals(1, app.stack().depth()),
                            () -> assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind()),
                            () -> assertEquals(before, app.stack().rows().stream().map(TuiRow::id).toList())
        );
    }

    @Test
    @DisplayName("back pops one level from the plan and activity levels")
    void backPopsOneLevelFromPlanAndActivity() throws Exception {
        openOverview(120, 30);

        // Plan level: back returns to the overview, it never closes the node.
        app.stack().select(rowOf("Plan One"));
        assertTrue(keys.handle(TuiKeyAction.OPEN_OBJECT));
        assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertAll(
                            () -> assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind()),
                            () -> assertEquals(1, app.stack().depth())
        );

        // Activity level: back returns to the plan.
        app.stack().select(rowOf("Plan One"));
        assertTrue(keys.handle(TuiKeyAction.OPEN_OBJECT));
        app.stack().select(rowOf("TASK-003"));
        assertTrue(keys.handle(TuiKeyAction.OPEN));
        assertEquals(TuiLevel.Kind.PLAN_ACTIVITY, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertAll(
                            () -> assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind()),
                            () -> assertEquals(2, app.stack().depth())
        );
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind());
    }

    @Test
    @DisplayName("back pops one level from the epic and project levels")
    void backPopsOneLevelFromEpicAndProject() throws Exception {
        openOverview(120, 30);

        // Epic level: back returns to the overview.
        app.stack().select(rowOf("Epic One"));
        assertTrue(keys.handle(TuiKeyAction.OPEN_OBJECT));
        assertEquals(TuiLevel.Kind.EPIC, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertAll(
                            () -> assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind()),
                            () -> assertEquals(1, app.stack().depth())
        );

        // Project level: back returns to the overview.
        var context = appContext();
        assertTrue(app.openProject(context.runtime(false), PROJECT, false, null));
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind());
        assertTrue(keys.handle(TuiKeyAction.BACK));
        assertAll(
                            () -> assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind()),
                            () -> assertEquals(1, app.stack().depth())
        );
    }

    @Test
    @DisplayName("back on a plan root stays on the plan and never closes a node")
    void backOnPlanRootStaysAndNeverCloses() throws Exception {
        open(120, 30, OverviewFullScreenApp.InitialSelection.plan(PLAN));
        assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind());
        var before = app.stack().rows().stream().map(TuiRow::id).toList();
        assertTrue(keys.handle(TuiKeyAction.BACK), "back on the plan root keeps the view open");
        assertAll(
                            () -> assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind()),
                            () -> assertEquals(1, app.stack().depth()),
                            () -> assertEquals(before, app.stack().rows().stream().map(TuiRow::id).toList(),
                                                "back did not close a node")
        );
    }

    private OperatorContext appContext() {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        return new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env), virtual::terminal, null);
    }
}

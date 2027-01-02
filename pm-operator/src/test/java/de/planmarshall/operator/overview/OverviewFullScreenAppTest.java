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
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.event.EventKind;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.EndedWorkItem;
import de.planmarshall.api.overview.EndedWorkPage;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.system.SystemWindow;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.operator.ClientEnvironment;
import de.planmarshall.operator.ConsoleNoticeBuffer;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.OverviewSavedState;
import de.planmarshall.operator.OverviewStateStore;
import de.planmarshall.operator.planview.ActivityKindsFixture;
import de.planmarshall.operator.projects.ProjectsExplorerLevel;
import de.planmarshall.operator.tui.TuiKeyAction;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiScreenDriver;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("OverviewFullScreenAppTest")
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
class OverviewFullScreenAppTest {

    /** A plan's question as the runtime announces it: by its address and its revision. */
    private static final String QUESTION_JSON = """
                        {"event":"decision.opened","scope":{"kind":"plan","id":"pln-console-history"},
                         "address":"pln-console-history/Q-1","revision":1}
                        """;

    private static final String STATUS_JSON = """
                        {
                          "status": "ready",
                          "version": "0.9.1",
                          "listener": "unix",
                          "running_since": "08:14",
                          "workers_count": 2,
                          "build_slots_used": 1,
                          "build_slots_total": 2
                        }
                        """;

    private static final String PROJECTS_JSON = """
                        {
                          "projects": [
                            {
                              "project_id": "pm-mcp-clients",
                              "display_name": "pm-mcp-clients",
                              "active_plans_count": 3,
                              "active_epics_count": 1,
                              "needs_operator_count": 2,
                              "needs_operator_summary": "decision",
                              "setup_needs_operator": false
                            },
                            {
                              "project_id": "plan-marshall",
                              "display_name": "plan-marshall",
                              "active_plans_count": 0,
                              "active_epics_count": 1,
                              "needs_operator_count": 1,
                              "needs_operator_summary": "setup",
                              "setup_needs_operator": true
                            }
                          ]
                        }
                        """;

    private static final String DETAIL_CLIENTS_JSON = """
                        {
                          "project_id": "pm-mcp-clients",
                          "display_name": "pm-mcp-clients",
                          "plans": [
                            {
                              "plan_id": "pln-console-history",
                              "title": "Console history of answers",
                              "current_phase": "refine",
                              "phase_state": "waiting_for_you",
                              "needs_operator_kind": "decision",
                              "needs_operator_count": 1,
                              "phase_entered_at": "2026-10-16T15:26:00Z",
                              "tasks_done": 0,
                              "tasks_total": 0
                            },
                            {
                              "plan_id": "pln-overview-resource",
                              "title": "Overview resource of the runtime",
                              "current_phase": "execute",
                              "phase_state": "running",
                              "tasks_done": 7,
                              "tasks_total": 12,
                              "epic_id": "epc-client-work",
                              "epic_title": "client work",
                              "pull_request_number": 214,
                              "pull_request_url": "https://github.com/plan-marshall/pm-mcp-clients/pull/214"
                            }
                          ],
                          "epics": [
                            {
                              "epic_id": "epc-client-work",
                              "title": "client work",
                              "running_plans_count": 1,
                              "staged_plans_count": 1,
                              "plans": [
                                {
                                  "plan_id": "pln-overview-resource",
                                  "title": "Overview resource of the runtime",
                                  "current_phase": "execute",
                                  "phase_state": "running",
                                  "tasks_done": 7,
                                  "tasks_total": 12
                                }
                              ]
                            }
                          ],
                          "alongside_landings": []
                        }
                        """;

    private static final String ENDED_CLIENTS_JSON = """
                        {
                          "project_id": "pm-mcp-clients",
                          "page": 1,
                          "total_pages": 1,
                          "has_newer": false,
                          "has_older": false,
                          "items": [
                            {
                              "item_id": "pln-relay-drops",
                              "kind": "plan",
                              "title": "Relay drops events on reconnect",
                              "outcome": "merged",
                              "ended_at": "2026-10-14T10:00:00Z"
                            }
                          ]
                        }
                        """;

    /** Three rows of what waits: a landing, a waiver and a stalled epic. */
    private static final String THREE_NEEDS_JSON = """
                        {"page":1,"total_pages":1,"has_newer":false,"has_older":false,"total":3,"items":[
                          {"kind":"landing_failed","plan":{"id":"pln-landing","title":"Landing of the relay"},
                           "since":"2026-10-20T11:00:00Z","blocks":"plan"},
                          {"kind":"waiver","link":"/api/v1/plans/fix-relay/decisions/WR-2","plan":{"id":"pln-waiver","title":"Waiver plan"},
                           "since":"2026-10-20T11:05:00Z","blocks":"plan"},
                          {"kind":"stalled","epic":{"id":"epc-stalled","title":"Stalled epic"},
                           "since":"2026-10-20T11:10:00Z","blocks":"epic"}]}
                        """;

    private final String epicId = Generators.letterStrings(4, 12).next();
    private final String epicTitle = Generators.letterStrings(4, 20).next();
    private RuntimeFixture fixture;
    private final Map<String, Integer> requestCounts = new ConcurrentHashMap<>();
    /** The list of what waits the fixture serves, or {@code null} to leave it unserved. */
    private volatile @Nullable String needsJson;
    /** Whether the runtime opens its event stream, or answers that there is none. */
    private volatile boolean eventsServed;
    /** The path the runtime answers with an error of its own, or {@code null} for none. */
    private volatile @Nullable String failingPath;
    private volatile String projectsJson = PROJECTS_JSON;
    private volatile String reportsJson = "{\"unread_count\":3,\"items\":[]}";
    /** The event stream the runtime opened last. */
    private volatile FakeRuntimeServer.@Nullable EventStream events;
    /** What the read of {@link #heldPath} waits for before it is answered. */
    private final CountDownLatch heldRead = new CountDownLatch(1);
    private volatile @Nullable String heldPath;
    private volatile String planState = "running";
    /** The routes of the plan whose task is live, or {@code null} to leave them unserved. */
    private volatile FakeRuntimeServer.@Nullable Handler liveRoutes;
    private final Clock clock = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        writeLiveRecord();
        fixture.writeToken("test-token");
        fixture.start((request, response) -> {
            var path = request.target();
            var reports = reportsJson;
            var projects = projectsJson;
            requestCounts.merge(path, 1, Integer::sum);
            if (path.equals(heldPath)) {
                awaitRelease(heldRead);
            }
            if (path.equals(failingPath)) {
                response.send(503, null, "");
                return;
            }
            var live = liveRoutes;
            if (live != null && path.startsWith("/api/v1/plans/pln-live/")) {
                live.handle(request, response);
            } else if (eventsServed && "/api/v1/events".equals(path)) {
                events = response.openEvents(200);
            } else if ("/api/v1/status".equals(path)) {
                response.json(200, STATUS_JSON);
            } else if ("/api/v1/projects".equals(path)) {
                response.json(200, projects);
            } else if ("/api/v1/projects/pm-mcp-clients".equals(path)) {
                response.json(200, DETAIL_CLIENTS_JSON);
            } else if ("/api/v1/projects/plan-marshall".equals(path)) {
                response.json(200, "{\"project_id\":\"plan-marshall\",\"display_name\":\"plan-marshall\",\"plans\":[],\"epics\":[],\"alongside_landings\":[]}");
            } else if ("/api/v1/plans/pln-overview-resource/process".equals(path)) {
                response.json(200, """
                                    {
                                      "plan_id": "pln-overview-resource",
                                      "title": "Overview resource of the runtime",
                                      "project": {"project_id": "pm-mcp-clients", "display_name": "pm-mcp-clients"},
                                      "epic": {"epic_id": "epc-client-work", "title": "client work"},
                                      "current_phase": "execute",
                                      "phase_state": "%s",
                                      "nodes": []
                                    }
                                    """.formatted(planState));
            } else if (("/api/v1/epics/" + epicId).equals(path)) {
                response.json(200, """
                                    {"epic_id":"%s","project_id":"pm-mcp-clients","display_name":"%s",
                                     "state":"running","auto_start":true,"overlap_max_files":0,"scope":1,"running":0,
                                     "workstreams":[],"sources":[],"landings":0,"events":[],
                                     "findings":{"new":0,"open":0,"kept":0},"watches":{"new":0,"open":0,"kept":0}}
                                    """.formatted(epicId, epicTitle));
            } else if (path.startsWith("/api/v1/projects/pm-mcp-clients/ended")) {
                response.json(200, ENDED_CLIENTS_JSON);
            } else if ("/api/v1/explorer/favourites".equals(path)) {
                response.send(204, null, "");
            } else if ("/api/v1/reports".equals(path)) {
                // What was held answers with what the runtime had when it was asked.
                response.json(200, reports);
            } else if ("/api/v1/machine/needs-operator".equals(path) && needsJson != null) {
                response.json(200, needsJson);
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private void writeLiveRecord() throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
    }

    private OperatorContext createContext(VirtualScreenTerminal virtual) {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        return new OperatorContext(
                            env,
                            fixture.base().getParent(),
                            true,
                            ClientEnvironment.capture(env),
                            virtual::terminal,
                            null
        );
    }

    private OverviewFullScreenApp createApp(VirtualScreenTerminal virtual, OverviewFullScreenApp.InitialSelection sel) {
        return createApp(virtual, sel, new ConsoleNoticeBuffer());
    }

    private OverviewFullScreenApp createApp(VirtualScreenTerminal virtual, OverviewFullScreenApp.InitialSelection sel,
                        ConsoleNoticeBuffer notices) {
        var context = createContext(virtual);
        var store = new OverviewStateStore(context.stateDirectory());
        return new OverviewFullScreenApp(context, virtual.terminal(), sel, clock, store, notices);
    }

    private static void await(String what, BooleanSupplier condition) {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) {
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(10));
        }
        assertTrue(condition.getAsBoolean(), () -> "timed out waiting for " + what);
    }

    private static String lines(OverviewFullScreenApp app) {
        return String.join("\n", app.stack().rows().stream().map(TuiRow::line).toList());
    }

    @Test
    @DisplayName("a changed epic mark is read again")
    void epicMarkChangeIsStructural() {
        assertTrue(OverviewFullScreenApp.isStructuralChange("epic.mark_changed"));
    }

    private static String marked(String json, String letters) {
        return json.replaceFirst("\\{", "{\"mark\":{\"letters\":\"" + letters + "\",\"colour\":\"indigo\"},");
    }

    @Test
    @DisplayName("a refresh puts the project's current mark in the project and the ended-work heading")
    void refreshedMarkReachesTheHeadings() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        var letters = Generators.fixedValues("QT", "PM", "Z2").next();
        app.loadInitialData(runtime);
        app.openProject(runtime, "pm-mcp-clients", false, null);

        app.applyRefreshedData(TuiLevel.Kind.PROJECT_BY_PLAN, "pm-mcp-clients",
                            ProjectDetailResponse.fromJson(marked(DETAIL_CLIENTS_JSON, letters)), null);
        var project = app.buildScreen().breadcrumb();
        app.openEnded(runtime, "pm-mcp-clients");
        app.applyRefreshedData(TuiLevel.Kind.ENDED, "pm-mcp-clients", null,
                            EndedWorkPage.fromJson(marked(ENDED_CLIENTS_JSON, letters)));
        var ended = app.buildScreen().breadcrumb();

        assertAll(
                            () -> assertTrue(project.contains("[" + letters + "] pm-mcp-clients"), project),
                            () -> assertTrue(ended.contains("[" + letters + "] pm-mcp-clients"), ended));
    }

    @Test
    @DisplayName("an ended epic the runtime no longer serves keeps the mark of its ended work row")
    void endedEpicFallbackKeepsItsMark() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        var letters = Generators.fixedValues("RH", "DK", "WV").next();
        var item = EndedWorkItem.fromMap(Map.of("id", "epc-ended", "kind", "epic", "title", "Ended epic",
                            "ended_at", "2026-10-14T10:00:00Z",
                            "mark", Map.of("letters", letters, "colour", "tone:1")));
        app.loadInitialData(runtime);
        app.openEnded(runtime, "pm-mcp-clients");
        app.applyRefreshedData(TuiLevel.Kind.ENDED, "pm-mcp-clients", null,
                            EndedWorkPage.fromJson(marked(ENDED_CLIENTS_JSON, "QT")));

        app.openEndedEpicView("pm-mcp-clients", item);

        var heading = app.buildScreen().breadcrumb();
        assertAll(
                            () -> assertTrue(heading.contains("[" + letters + "] "), heading),
                            () -> assertTrue(heading.contains("[QT] pm-mcp-clients"), heading));
    }

    @Test
    @DisplayName("isStructuralChange detects prefix matches, specific events, and non-structural events")
    void isStructuralChange() {
        assertTrue(OverviewFullScreenApp.isStructuralChange("project.created"));
        assertTrue(OverviewFullScreenApp.isStructuralChange("phase.entered"));
        assertTrue(OverviewFullScreenApp.isStructuralChange("scope.changed"));
        assertTrue(OverviewFullScreenApp.isStructuralChange("hold.acquired"));
        assertTrue(OverviewFullScreenApp.isStructuralChange("condition.met"));
        assertTrue(OverviewFullScreenApp.isStructuralChange("task.completed"));
        assertTrue(OverviewFullScreenApp.isStructuralChange("needs_operator.changed"));
        assertTrue(OverviewFullScreenApp.isStructuralChange("reset"));
        assertTrue(OverviewFullScreenApp.isStructuralChange("plan.change_captured"),
                            "a capture is read again, as the design's Live section says");

        assertTrue(OverviewFullScreenApp.isStructuralChange("state.entered"));
        assertTrue(OverviewFullScreenApp.isStructuralChange("state.left"));
        assertTrue(OverviewFullScreenApp.isStructuralChange("instance.changed"));

        // Non-structural
        assertFalse(OverviewFullScreenApp.isStructuralChange("chat.ended"));
        assertFalse(OverviewFullScreenApp.isStructuralChange(""));
    }

    @Test
    @DisplayName("categoryOf maps the resolved notice kinds to notice buffer categories")
    void categoryOf() {
        assertEquals(ConsoleNoticeBuffer.Category.DECISION, OverviewFullScreenApp.categoryOf("question"));
        assertEquals(ConsoleNoticeBuffer.Category.DECISION, OverviewFullScreenApp.categoryOf("waiver"));
        assertEquals(ConsoleNoticeBuffer.Category.DECISION,
                            OverviewFullScreenApp.categoryOf(EventKind.WAIVER.notice()),
                            "a waiver's notice kind is the contract's kind waiver");
        assertEquals(ConsoleNoticeBuffer.Category.DECISION, OverviewFullScreenApp.categoryOf("answered_elsewhere"));
        assertEquals(ConsoleNoticeBuffer.Category.REPORT, OverviewFullScreenApp.categoryOf("report"));
        assertEquals(ConsoleNoticeBuffer.Category.NEED, OverviewFullScreenApp.categoryOf("stalled"));
        assertEquals(ConsoleNoticeBuffer.Category.NEED, OverviewFullScreenApp.categoryOf("random"));
        assertEquals(ConsoleNoticeBuffer.Category.NEED, OverviewFullScreenApp.categoryOf(null));
    }

    @Test
    @DisplayName("! on a row of what waits runs exactly the command that row prints")
    void bangOnANeedsRowRunsThePrintedCommand() throws Exception {
        needsJson = THREE_NEEDS_JSON;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        app.loadInitialData(createContext(virtual).runtime(false));
        var ran = new ArrayList<List<String>>();
        app.verbRunner(args -> {
            ran.add(List.of(args));
            return 0;
        });
        var handler = app.keyHandler();

        var printed = new ArrayList<String>();
        for (var title : List.of("Landing of the relay", "Waiver plan", "Stalled epic")) {
            app.stack().select(rowOf(app, title));
            var item = app.selectedNeedsItem();
            assertNotNull(item, title);
            printed.add(OverviewFormatting.formatNeedsItemCommand(item));
            assertTrue(handler.handle(TuiKeyAction.WAITS));
        }

        assertEquals(List.of("plan pln-landing", "answer WR-2", "epic epc-stalled"), printed);
        assertEquals(List.of("plan pln-landing", "answer fix-relay/WR-2", "epic epc-stalled"),
                            ran.stream().map(words -> String.join(" ", words)).toList(),
                            "! runs what the row prints, a decision by its full address, and nothing else");
    }

    private static String rowOf(OverviewFullScreenApp app, String title) {
        return app.stack().visibleRows().stream()
                            .filter(row -> row.line().contains(title))
                            .findFirst()
                            .orElseThrow(() -> new AssertionError("no row names " + title + ": "
                                                + app.stack().visibleRows()))
                            .id();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "{not-valid-json", "[]"})
    @DisplayName("an event without a readable frame holds no notice and reads nothing")
    void unreadableLiveEvent(@Nullable String data) throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var notices = new ConsoleNoticeBuffer();
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT, notices);
        app.loadInitialData(createContext(virtual).runtime(false));
        notices.activate();
        requestCounts.clear();

        // The name alone would hold a notice and read the levels again.
        app.handleLiveEvent("decision.opened", data);
        app.handleLiveEvent("project.updated", data);

        assertFalse(notices.hasHeldNotices());
        assertEquals(Map.of(), requestCounts);
    }

    @Test
    @DisplayName("a question's event is held as a notice, a structural one reads the levels again")
    void handleLiveEvent() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var notices = new ConsoleNoticeBuffer();
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT, notices);
        app.loadInitialData(createContext(virtual).runtime(false));
        notices.activate();
        assertFalse(notices.hasHeldNotices());

        app.handleLiveEvent("decision.opened", QUESTION_JSON);

        assertTrue(notices.hasHeldNotices());

        needsJson = THREE_NEEDS_JSON;
        assertFalse(lines(app).contains("Stalled epic"), lines(app));

        app.handleLiveEvent("project.updated", "{\"event\":\"project.updated\"}");

        assertTrue(lines(app).contains("Stalled epic"), lines(app));
    }

    @Test
    @DisplayName("the view is connected while the event stream is open and not after it broke")
    void handleSseDisconnect() throws Exception {
        eventsServed = true;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        assertFalse(app.buildScreen().connected(), "nothing is connected before the view runs");
        var view = show(app);
        await("the open stream", () -> app.buildScreen().connected());

        fixture.stop();

        await("the broken stream", () -> !app.buildScreen().connected());
        leave(virtual, view);
    }

    @Test
    @DisplayName("a read that ends after the operator left signals nothing to the terminal")
    void readAfterLeavingSignalsNothing() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var signals = new AtomicInteger();
        virtual.terminal().handle(Terminal.Signal.WINCH, _ -> signals.incrementAndGet());
        app.refreshReports();
        assertEquals(1, signals.get(), "the open view is drawn again");
        app.stop();

        app.refreshReports();

        assertAll(
                            () -> assertEquals(2, requestsOf("/api/v1/reports"), "the read ended"),
                            () -> assertEquals(1, signals.get(), "the terminal belongs to what runs next"));
    }

    @Test
    @DisplayName("a read that ends when the terminal is closed already ends without a failure")
    void readAfterTheTerminalClosed() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        // As the handler a dialogue's line reader leaves behind: it asks the terminal for its size.
        virtual.terminal().handle(Terminal.Signal.WINCH, _ -> virtual.terminal().getSize());
        virtual.close();

        assertDoesNotThrow(app::refreshReports);

        assertEquals(1, requestsOf("/api/v1/reports"));
    }

    @Test
    @DisplayName("a refused event stream leaves the view reconnecting, and the view reads again once it is back")
    void refusedEventStreamIsNoConnection() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        assertFalse(app.buildScreen().connected(), "a refused stream is no connection");
        var reads = requestsOf("/api/v1/reports");

        eventsServed = true;

        await("the open stream", () -> app.buildScreen().connected());
        await("the reports read again", () -> requestsOf("/api/v1/reports") > reads);
        leave(virtual, view);
    }

    @Test
    @DisplayName("after a loss the header counts are read again on every level, and a level below when it is shown")
    void everyOpenLevelIsReadAgainAfterALoss() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        app.openProject(createContext(virtual).runtime(false), "pm-mcp-clients", false, null);
        assertEquals(0, app.buildScreen().needsCount(), "nothing waited before the loss");

        needsJson = THREE_NEEDS_JSON;
        eventsServed = true;

        await("the counts of the header", () -> app.buildScreen().needsCount() == 3);
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.buildScreen().kind());
        virtual.type("\u001b");
        await("the overview with what waits now", () -> lines(app).contains("Stalled epic"));
        leave(virtual, view);
    }

    @ParameterizedTest(name = "a failed read of {0}")
    @ValueSource(strings = {"/api/v1/reports", "/api/v1/plans/pln-overview-resource/process",
                        "/api/v1/projects/pm-mcp-clients"})
    @DisplayName("after a loss the view stays reconnecting until every read was answered, and still takes live events")
    void unansweredReadAfterALossIsTriedAgain(String path) throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var notices = new ConsoleNoticeBuffer();
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT, notices);
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        assertTrue(app.openPlan(createContext(virtual).runtime(false), "pln-overview-resource", null));
        failingPath = path;
        var reads = requestsOf(path);

        eventsServed = true;

        await("the failed read tried again", () -> requestsOf(path) >= reads + 2);
        assertFalse(app.buildScreen().connected(), "what is shown may be older than the loss");
        Objects.requireNonNull(events).send("decision.opened", QUESTION_JSON);
        await("the live event", notices::hasHeldNotices);
        failingPath = null;
        await("the connection", () -> app.buildScreen().connected());
        leave(virtual, view);
    }

    @ParameterizedTest(name = "a failed read of {0}")
    @ValueSource(strings = {"/api/v1/plans/pln-live/holds", "/api/v1/plans/pln-live/process"})
    @DisplayName("after a loss a read another class makes for the open level is tried again too")
    void unansweredDelegatedReadAfterALossIsTriedAgain(String path) throws Exception {
        var title = Generators.letterStrings(4, 20).next();
        var head = Generators.letterStrings(12, 12).next();
        liveRoutes = (request, response) -> {
            switch (request.target()) {
                case "/api/v1/plans/pln-live/process" -> response.json(200, """
                                    {"plan_id":"pln-live","title":"%s","current_phase":"execute","phase_state":"held",
                                     "project":{"project_id":"pm-mcp-clients","display_name":"pm-mcp-clients"},"nodes":[]}
                                    """.formatted(title));
                case "/api/v1/plans/pln-live/holds" -> response.json(200, "[]");
                case "/api/v1/plans/pln-live/changes" -> response.json(200, """
                                    {"plan_id":"pln-live","state":"captured","head":"%s","base_ref":"main","files":[]}
                                    """.formatted(head));
                default -> response.send(404, null, "");
            }
        };
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        assertTrue(app.openPlan(createContext(virtual).runtime(false), "pln-live", null));
        if (path.endsWith("/process")) {
            // The keys of a level apply once it is drawn.
            virtual.terminal().raise(Terminal.Signal.WINCH);
            await("the plan on the screen", () -> String.join("\n", virtual.lines()).contains("Held, waits for you"));
            virtual.type("d");
            await("the changes", () -> app.buildScreen().kind() == TuiLevel.Kind.PLAN_CHANGES);
        }
        failingPath = path;
        var reads = requestsOf(path);

        eventsServed = true;

        await("the failed read tried again", () -> requestsOf(path) >= reads + 2);
        assertFalse(app.buildScreen().connected(), "what is shown may be older than the loss");
        failingPath = null;
        await("the connection", () -> app.buildScreen().connected());
        leave(virtual, view);
    }

    @Test
    @DisplayName("a read the runtime accepts and never answers is given up and made again (PLAN-27 L3-3)")
    void silentReadIsMadeAgain() throws Exception {
        var path = "/api/v1/projects/pm-mcp-clients";
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        app.answerLimit(Duration.ofMillis(200));
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        heldPath = path;
        var reads = requestsOf(path);

        eventsServed = true;

        await("the silent read made again", () -> requestsOf(path) >= reads + 2);
        heldPath = null;
        await("the connection", () -> app.buildScreen().connected());
        heldRead.countDown();
        leave(virtual, view);
    }

    @Test
    @DisplayName("the reading the view repeats never starts a runtime, not on an epic either (PLAN-27 L3-1)")
    void readingAnEpicStartsNoRuntime() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        app.loadInitialData(runtime);
        assertTrue(app.openEpicView(epicId));
        fixture.stop();
        Files.deleteIfExists(fixture.paths().socket());

        app.refreshActiveLevels();

        assertFalse(Files.exists(fixture.paths().runtimeStartLock()), "a start takes this lock first");
    }

    @Test
    @DisplayName("the hold of a plan is read again within the limit of the other reads")
    void silentHoldReadIsGivenUp() throws Exception {
        planState = "held";
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        app.answerLimit(Duration.ofSeconds(2));
        app.loadInitialData(createContext(virtual).runtime(false));
        assertTrue(app.openPlan(createContext(virtual).runtime(false), "pln-overview-resource", null));
        heldPath = "/api/v1/plans/pln-overview-resource/holds";
        var reads = requestsOf(heldPath);

        try {
            assertTimeoutPreemptively(Duration.ofSeconds(20), app::refreshActiveLevels);
        } finally {
            heldRead.countDown();
        }

        assertTrue(requestsOf(heldPath) > reads, "the hold was read");
    }

    @Test
    @DisplayName("a level read again when it is shown is tried again until its read was answered")
    void unansweredReadOfAReturnedLevelIsTriedAgain() throws Exception {
        var path = "/api/v1/projects/pm-mcp-clients";
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        app.openProject(createContext(virtual).runtime(false), "pm-mcp-clients", false, null);
        assertTrue(app.openPlan(createContext(virtual).runtime(false), "pln-overview-resource", null));
        eventsServed = true;
        await("the connection", () -> app.buildScreen().connected());
        failingPath = path;
        var reads = requestsOf(path);

        virtual.type("\u001b");

        await("the failed read tried again", () -> requestsOf(path) >= reads + 2);
        assertFalse(app.buildScreen().connected(), "the rows are older than the loss");
        failingPath = null;
        await("the connection", () -> app.buildScreen().connected());
        leave(virtual, view);
    }

    @Test
    @DisplayName("a level opened while the overview is read again leaves neither the counts nor the overview old")
    void levelOpenedDuringTheRecoveryKeepsTheCountsCurrent() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        needsJson = THREE_NEEDS_JSON;
        var reads = requestsOf("/api/v1/projects");
        heldPath = "/api/v1/projects";

        eventsServed = true;

        await("the read of the projects", () -> requestsOf("/api/v1/projects") > reads);
        assertTrue(app.openPlan(createContext(virtual).runtime(false), "pln-overview-resource", null));
        heldRead.countDown();
        await("the connection", () -> app.buildScreen().connected());
        assertEquals(3, app.buildScreen().needsCount());
        virtual.type("\u001b");
        await("the overview with what waits now", () -> lines(app).contains("Stalled epic"));
        leave(virtual, view);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"phase.changed, 2", "runtime.draining, 1"})
    @DisplayName("an event that arrives during the reading after a loss is followed by another reading")
    void eventDuringTheRecoveryIsReadAfterIt(String event, int readsBefore) throws Exception {
        var path = "/api/v1/projects";
        var virtual = VirtualScreenTerminal.create(120, 30);
        var notices = new ConsoleNoticeBuffer();
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT, notices);
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        var reads = requestsOf(path);
        heldPath = path;
        eventsServed = true;
        await("the reading after the loss", () -> requestsOf(path) == reads + 1);

        Objects.requireNonNull(events).send(event, "{\"event\":\"" + event + "\"}");
        await("the reading the event asks for", () -> requestsOf(path) == reads + readsBefore);
        // The listener has handled the event once it takes the next one.
        if (readsBefore == 1) {
            events.send("decision.opened", QUESTION_JSON);
            await("the event after it", notices::hasHeldNotices);
        }
        heldRead.countDown();

        await("a reading that is newer than both", () -> requestsOf(path) >= reads + readsBefore + 1);
        await("the connection", () -> app.buildScreen().connected());
        leave(virtual, view);
    }

    @Test
    @DisplayName("a report read during the reading after a loss is followed by another reading")
    void reportReadDuringTheRecoveryIsReadAfterIt() throws Exception {
        var path = "/api/v1/reports";
        var reportId = Generators.letterStrings(4, 12).next();
        reportsJson = """
                            {"unread_count":1,"items":[{"id":"%s","from":{"project_id":"pm-mcp-clients"},"kind":"plan.ended","subject":"%s",
                             "created_at":"2026-10-20T10:00:00Z"}]}
                            """.formatted(reportId, Generators.letterStrings(4, 20).next());
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        app.openReports();
        virtual.terminal().raise(Terminal.Signal.WINCH);
        await("the reports on the screen", () -> String.join("\n", virtual.lines()).contains("Reports"));
        var reads = requestsOf(path);
        heldPath = path;
        eventsServed = true;
        await("the reading after the loss", () -> requestsOf(path) == reads + 1);

        virtual.type("m");
        await("the report read", () -> app.buildScreen().reportsCount() == 0);
        reportsJson = "{\"unread_count\":0,\"items\":[]}";
        var before = requestsOf(path);
        heldRead.countDown();

        // One of the reading itself for the header, the others of the reading that follows.
        await("a reading that is newer than the act", () -> requestsOf(path) >= before + 3);
        await("the list without the report the older answer had", () -> app.buildScreen().rows().stream()
                            .noneMatch(row -> row.id().contains(reportId)));
        leave(virtual, view);
    }

    @Test
    @DisplayName("an order of the favourites changed during the reading after a loss is not undone by its older answer")
    void favouriteMovedDuringTheRecoveryKeepsItsPlace() throws Exception {
        var path = "/api/v1/projects";
        var first = Generators.letterStrings(4, 8).next() + "-1";
        var second = Generators.letterStrings(4, 8).next() + "-2";
        projectsJson = favourites(first, second);
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.explorerRoot());
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        await("the favourites on the screen", () -> String.join("\n", virtual.lines()).contains(second));
        app.stack().select(ProjectsExplorerLevel.projectRowId(ProjectsExplorerLevel.GROUP_FAVOURITES, first));
        var reads = requestsOf(path);
        heldPath = path;
        eventsServed = true;
        await("the reading after the loss", () -> requestsOf(path) == reads + 1);

        virtual.type("J");
        await("the new order sent", () -> requestsOf("/api/v1/explorer/favourites") == 1);
        projectsJson = favourites(second, first);
        heldRead.countDown();

        await("a reading that is newer than the act", () -> requestsOf(path) >= reads + 2);
        await("the new order", () -> lines(app).indexOf(second) < lines(app).indexOf(first));
        leave(virtual, view);
    }

    private static String favourites(String... ids) {
        var rows = Stream.of(ids).map("""
                            {"project_id":"%1$s","display_name":"%1$s","readiness":"ready","is_favourite":true,
                             "is_released":false}
                            """::formatted).toList();
        return "{\"favourites\":[" + String.join(",", rows) + "],\"recent\":[],\"projects\":[]}";
    }

    @Test
    @DisplayName("a reload the runtime does not answer is tried again")
    void unansweredReloadIsTriedAgain() throws Exception {
        var path = "/api/v1/plans/pln-overview-resource/process";
        eventsServed = true;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("the connection", () -> app.buildScreen().connected());
        assertTrue(app.openPlan(createContext(virtual).runtime(false), "pln-overview-resource", null));
        failingPath = path;
        var reads = requestsOf(path);

        virtual.type("r");

        await("the failed read tried again", () -> requestsOf(path) >= reads + 2);
        assertFalse(app.buildScreen().connected(), "the rows are older than the reload");
        failingPath = null;
        await("the connection", () -> app.buildScreen().connected());
        leave(virtual, view);
    }

    @Test
    @DisplayName("Esc to a level that is read again shows it before the runtime answers")
    void backDoesNotWaitForTheRuntime() throws Exception {
        var path = "/api/v1/projects/pm-mcp-clients";
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        app.openProject(createContext(virtual).runtime(false), "pm-mcp-clients", false, null);
        assertTrue(app.openPlan(createContext(virtual).runtime(false), "pln-overview-resource", null));
        eventsServed = true;
        await("the connection", () -> app.buildScreen().connected());
        await("the plan on the screen", () -> !String.join("\n", virtual.lines()).contains("reconnecting"));
        heldPath = path;

        virtual.type("\u001b");

        await("the project drawn, marked as old", () -> String.join("\n", virtual.lines()).contains("reconnecting"));
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind());
        heldRead.countDown();
        await("the connection", () -> app.buildScreen().connected());
        leave(virtual, view);
    }

    @Test
    @DisplayName("a level covered while it is read again after a loss is read when it is shown")
    void levelCoveredDuringTheRecoveryIsReadWhenShown() throws Exception {
        var path = "/api/v1/projects/pm-mcp-clients";
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("a second try", () -> requestsOf("/api/v1/events") >= 2);
        app.openProject(createContext(virtual).runtime(false), "pm-mcp-clients", false, null);
        var reads = requestsOf(path);
        heldPath = path;
        eventsServed = true;
        await("the reading after the loss", () -> requestsOf(path) > reads);
        assertTrue(app.openPlan(createContext(virtual).runtime(false), "pln-overview-resource", null));
        heldRead.countDown();
        await("the connection", () -> app.buildScreen().connected());
        var before = requestsOf(path);

        virtual.type("\u001b");

        await("the project read again", () -> requestsOf(path) > before);
        await("the connection", () -> app.buildScreen().connected());
        leave(virtual, view);
    }

    @Test
    @DisplayName("a project whose read the runtime does not answer keeps its rows on the overview")
    void unansweredProjectKeepsItsRows() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        app.loadInitialData(runtime);
        var shown = lines(app);
        assertTrue(shown.contains("Overview resource of the runtime"), shown);

        failingPath = "/api/v1/projects/pm-mcp-clients";
        app.refreshActiveLevels();

        assertEquals(shown, lines(app), "no row is removed for being unreachable");
    }

    @Test
    @DisplayName("what waits stays on the overview while the runtime does not answer its read")
    void unansweredNeedsKeepTheirRows() throws Exception {
        needsJson = THREE_NEEDS_JSON;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        app.loadInitialData(createContext(virtual).runtime(false));
        assertTrue(lines(app).contains("Stalled epic"), lines(app));

        failingPath = "/api/v1/machine/needs-operator";
        app.refreshActiveLevels();

        assertTrue(lines(app).contains("Stalled epic"), lines(app));
    }

    @Test
    @DisplayName("a project whose view is switched while an event reads it is read again")
    void viewSwitchedDuringAReadingIsReadAfterIt() throws Exception {
        var path = "/api/v1/projects/pm-mcp-clients";
        eventsServed = true;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("the connection", () -> app.buildScreen().connected());
        assertTrue(app.openProject(createContext(virtual).runtime(false), "pm-mcp-clients", false, null));
        virtual.terminal().raise(Terminal.Signal.WINCH);
        await("the project on the screen", () -> virtual.lines().getFirst().contains("pm-mcp-clients"));
        var reads = requestsOf(path);
        heldPath = path;
        Objects.requireNonNull(events).send("phase.changed", "{\"event\":\"phase.changed\"}");
        await("the reading of the event", () -> requestsOf(path) == reads + 1);

        virtual.type("\t");
        await("the other view", () -> app.buildScreen().kind() == TuiLevel.Kind.PROJECT_BY_EPIC);
        heldRead.countDown();

        await("a reading of the other view", () -> requestsOf(path) >= reads + 2);
        leave(virtual, view);
    }

    @Test
    @DisplayName("figures of the system view the runtime does not answer for the operator's choice are read again")
    void unansweredSystemChoiceIsTriedAgain() throws Exception {
        var path = "/api/v1/system?window=" + SystemWindow.TODAY.value();
        eventsServed = true;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("the connection", () -> app.buildScreen().connected());
        app.openSystem(SystemWindow.HOUR.value(), null, null);
        virtual.terminal().raise(Terminal.Signal.WINCH);
        await("the system view on the screen", () -> virtual.lines().getFirst().contains("System"));
        failingPath = path;

        virtual.type("w");

        await("the failed read tried again", () -> requestsOf(path) >= 2);
        assertFalse(app.buildScreen().connected(), "the figures were not answered");
        failingPath = null;
        await("the connection", () -> app.buildScreen().connected());
        leave(virtual, view);
    }

    @Test
    @DisplayName("reports the runtime does not answer when they are opened are read again")
    void unansweredReportsOnOpeningAreTriedAgain() throws Exception {
        var path = "/api/v1/reports";
        var subject = Generators.letterStrings(4, 20).next();
        eventsServed = true;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("the connection", () -> app.buildScreen().connected());
        reportsJson = """
                            {"unread_count":1,"items":[{"id":"%s","from":{"project_id":"pm-mcp-clients"},"kind":"plan.ended","subject":"%s",
                             "created_at":"2026-10-20T10:00:00Z"}]}
                            """.formatted(Generators.letterStrings(4, 12).next(), subject);
        failingPath = path;
        var reads = requestsOf(path);

        virtual.type("R");

        await("the failed read tried again", () -> requestsOf(path) >= reads + 2);
        assertFalse(app.buildScreen().connected(), "the reports were not answered");
        failingPath = null;
        await("the reports", () -> lines(app).contains(subject));
        await("the connection", () -> app.buildScreen().connected());
        assertNull(app.buildScreen().status(), "the reports are there");
        leave(virtual, view);
    }

    @Test
    @DisplayName("figures the runtime does not answer when the system view is opened are read again")
    void unansweredSystemOnOpeningIsTriedAgain() throws Exception {
        var path = "/api/v1/system?window=" + SystemWindow.fromValue(null).value();
        eventsServed = true;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("the connection", () -> app.buildScreen().connected());
        failingPath = path;

        virtual.type("S");

        await("the failed read tried again", () -> requestsOf(path) >= 2);
        assertFalse(app.buildScreen().connected(), "the figures were not answered");
        failingPath = null;
        await("the connection", () -> app.buildScreen().connected());
        leave(virtual, view);
    }

    @Test
    @DisplayName("what the runtime does not answer when the view opens is read again")
    void unansweredReadOnStartIsTriedAgain() throws Exception {
        var path = "/api/v1/projects";
        failingPath = path;
        eventsServed = true;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);

        var view = show(app);

        await("the open stream", () -> events != null);
        await("the failed read tried again", () -> requestsOf(path) >= 3);
        assertFalse(app.buildScreen().connected(), "the projects were not answered");
        failingPath = null;
        await("the connection", () -> app.buildScreen().connected());
        leave(virtual, view);
    }

    @ParameterizedTest(name = "the event stream is served: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("Esc to the changes of a plan shows them before the runtime answers, and reads them again")
    void backToTheChangesDoesNotWaitForTheRuntime(boolean streamServed) throws Exception {
        var path = "/api/v1/plans/pln-live/changes";
        var title = Generators.letterStrings(4, 20).next();
        var file = Generators.letterStrings(4, 12).next() + ".java";
        var head = Generators.letterStrings(12, 12).next();
        liveRoutes = (request, response) -> {
            switch (request.target()) {
                case "/api/v1/plans/pln-live/process" -> response.json(200, """
                                    {"plan_id":"pln-live","title":"%s","current_phase":"execute","phase_state":"held",
                                     "project":{"project_id":"pm-mcp-clients","display_name":"pm-mcp-clients"},"nodes":[]}
                                    """.formatted(title));
                case "/api/v1/plans/pln-live/changes" -> response.json(200, """
                                    {"plan_id":"pln-live","state":"captured","head":"%s","base_ref":"main",
                                     "files":[{"path":"%s","status":"modified","added":2,"removed":1,"binary":false,"unplanned":false}]}
                                    """.formatted(head, file));
                default -> response.send(404, null, "");
            }
        };
        eventsServed = streamServed;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var view = show(app);
        await("the answer to the event stream",
                            () -> streamServed ? app.buildScreen().connected() : requestsOf("/api/v1/events") >= 2);
        assertTrue(app.openPlan(createContext(virtual).runtime(false), "pln-live", null));
        virtual.terminal().raise(Terminal.Signal.WINCH);
        await("the plan on the screen", () -> String.join("\n", virtual.lines()).contains("Held, waits for you"));
        virtual.type("d");
        await("the changes on the screen", () -> String.join("\n", virtual.lines()).contains(file));
        virtual.type("R");
        await("the reports on the screen", () -> !String.join("\n", virtual.lines()).contains(file));
        var reads = requestsOf(path);
        heldPath = path;

        virtual.type("\u001b");

        await("the changes drawn", () -> String.join("\n", virtual.lines()).contains(file));
        await("the changes read again", () -> requestsOf(path) == reads + 1);
        heldRead.countDown();
        leave(virtual, view);
    }

    private static Thread show(OverviewFullScreenApp app) {
        return Thread.ofPlatform().start(() -> {
            try {
                app.run(new PrintWriter(new StringWriter()));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private static void leave(VirtualScreenTerminal virtual, Thread view) throws InterruptedException {
        virtual.type("q");
        view.join(TimeUnit.SECONDS.toMillis(5));
        assertFalse(view.isAlive(), "q leaves the view");
    }

    @Test
    @DisplayName("Ctrl+C at the key a command waits for leaves without reading the level again (CR2-004)")
    void interruptAtTheAwaitedKeyReadsNothing() throws Exception {
        eventsServed = true;
        needsJson = THREE_NEEDS_JSON;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var ran = new CountDownLatch(1);
        app.verbRunner(_ -> {
            ran.countDown();
            return 0;
        });
        var view = show(app);
        await("the connection", () -> app.buildScreen().connected());
        app.stack().select(rowOf(app, "Stalled epic"));
        var reads = requestsOf("/api/v1/machine/needs-operator");

        virtual.type("!");
        assertTrue(ran.await(5, TimeUnit.SECONDS), "the command ran");
        virtual.type("\u0003");
        view.join(TimeUnit.SECONDS.toMillis(5));

        assertFalse(view.isAlive(), "Ctrl+C leaves the view");
        assertEquals(reads, requestsOf("/api/v1/machine/needs-operator"));
    }

    @Test
    @DisplayName("a read of an epic that ends late leaves the level opened meanwhile as it is")
    void lateEpicReadLeavesTheNewLevel() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        app.loadInitialData(createContext(virtual).runtime(false));
        assertTrue(app.openEpicView(epicId));

        assertLateReadLeavesTheNewLevel(app, virtual, "/api/v1/epics/" + epicId);
    }

    @Test
    @DisplayName("a read of the projects that ends late leaves the level opened meanwhile as it is")
    void lateExplorerReadLeavesTheNewLevel() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.explorerRoot());
        app.loadInitialData(createContext(virtual).runtime(false));

        assertLateReadLeavesTheNewLevel(app, virtual, "/api/v1/projects");
    }

    private void assertLateReadLeavesTheNewLevel(OverviewFullScreenApp app, VirtualScreenTerminal virtual,
                        String path) throws Exception {
        var reads = requestsOf(path);
        heldPath = path;
        var refresh = Thread.ofPlatform().start(app::refreshActiveLevels);
        await("the read", () -> requestsOf(path) > reads);
        assertTrue(app.openProject(createContext(virtual).runtime(false), "pm-mcp-clients", false, null));
        var opened = lines(app);

        heldRead.countDown();
        refresh.join(TimeUnit.SECONDS.toMillis(5));

        assertFalse(refresh.isAlive(), "the read ended");
        assertEquals(opened, lines(app));
    }

    private static void awaitRelease(CountDownLatch release) {
        try {
            assertTrue(release.await(5, TimeUnit.SECONDS), "the read was released");
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    private int requestsOf(String path) {
        return requestCounts.getOrDefault(path, 0);
    }

    @Test
    @DisplayName("fetchTargetDetail and fetchTargetEnded validate kinds and project IDs")
    void fetchTargetDetailAndEnded() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);

        // fetchTargetDetail
        assertNull(app.fetchTargetDetail(runtime, TuiLevel.Kind.OVERVIEW, "pm-mcp-clients"));
        assertNull(app.fetchTargetDetail(runtime, TuiLevel.Kind.PROJECT_BY_PLAN, null));
        assertNotNull(app.fetchTargetDetail(runtime, TuiLevel.Kind.PROJECT_BY_PLAN, "pm-mcp-clients"));
        assertNotNull(app.fetchTargetDetail(runtime, TuiLevel.Kind.PROJECT_BY_EPIC, "pm-mcp-clients"));
        assertNull(app.fetchTargetDetail(runtime, TuiLevel.Kind.PROJECT_BY_PLAN, "unknown-project"));

        // fetchTargetEnded
        assertNull(app.fetchTargetEnded(runtime, TuiLevel.Kind.OVERVIEW, "pm-mcp-clients"));
        assertNull(app.fetchTargetEnded(runtime, TuiLevel.Kind.ENDED, null));
        assertNotNull(app.fetchTargetEnded(runtime, TuiLevel.Kind.ENDED, "pm-mcp-clients"));
        assertNull(app.fetchTargetEnded(runtime, TuiLevel.Kind.ENDED, "unknown-project"));
    }

    @Test
    @DisplayName("fetchProjects and fetchUnreadReports populate cached data")
    void fetchProjectsAndReports() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);

        app.fetchProjects(runtime);
        app.fetchUnreadReports(runtime);

        var screen = app.buildScreen();
        assertEquals(3, screen.reportsCount());
    }

    @Test
    @DisplayName("isCurrentProjectSetupNeedingOperator checks cached project summary")
    void isCurrentProjectSetupNeedingOperator() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);

        // Initially no cached projects or detail
        assertFalse(app.isCurrentProjectSetupNeedingOperator());

        app.fetchProjects(runtime);
        // Still no detail
        assertFalse(app.isCurrentProjectSetupNeedingOperator());

        // Open pm-mcp-clients (setupNeedsOperator == false)
        app.openProject(runtime, "pm-mcp-clients", false, null);
        assertFalse(app.isCurrentProjectSetupNeedingOperator());

        // Open plan-marshall (setupNeedsOperator == true)
        app.openProject(runtime, "plan-marshall", false, null);
        assertTrue(app.isCurrentProjectSetupNeedingOperator());
    }

    @Test
    @DisplayName("openProject and openEnded handle blank and invalid IDs")
    void openProjectAndEnded() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);

        app.openProject(runtime, null, false, null);
        app.openProject(runtime, "   ", false, null);
        app.openProject(runtime, "unknown-project", false, null);
        assertEquals(0, app.stack().depth());

        app.openEnded(runtime, null);
        app.openEnded(runtime, "   ");
        app.openEnded(runtime, "unknown-project");
        assertEquals(0, app.stack().depth());
    }

    @Test
    @DisplayName("applyRefreshedData puts what was read in the level it was read for, and in no other")
    void applyRefreshedData() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        var renamed = "Renamed " + Generators.letterStrings(6, 12).next();
        var detail = ProjectDetailResponse.fromJson(DETAIL_CLIENTS_JSON.replace("Console history of answers", renamed));
        var ended = EndedWorkPage.fromJson(ENDED_CLIENTS_JSON.replace("Relay drops events on reconnect", renamed));
        app.loadInitialData(runtime);

        var overviewBefore = lines(app);
        app.applyRefreshedData(TuiLevel.Kind.PROJECT_BY_PLAN, "pm-mcp-clients", detail, null);
        assertEquals(overviewBefore, lines(app), "the overview takes no project's detail");

        needsJson = THREE_NEEDS_JSON;
        app.applyRefreshedData(TuiLevel.Kind.OVERVIEW, null, null, null);
        assertTrue(lines(app).contains("Stalled epic"), lines(app));

        app.openProject(runtime, "pm-mcp-clients", false, null);
        assertFalse(lines(app).contains(renamed), lines(app));
        app.applyRefreshedData(TuiLevel.Kind.PROJECT_BY_PLAN, "another-project", detail, null);
        assertFalse(lines(app).contains(renamed), "another project's detail is not taken: " + lines(app));
        app.applyRefreshedData(TuiLevel.Kind.PROJECT_BY_PLAN, "pm-mcp-clients", detail, null);
        assertTrue(lines(app).contains(renamed), lines(app));

        app.openEnded(runtime, "pm-mcp-clients");
        assertFalse(lines(app).contains(renamed), lines(app));
        app.applyRefreshedData(TuiLevel.Kind.ENDED, "pm-mcp-clients", null, ended);
        assertTrue(lines(app).contains(renamed), lines(app));
    }

    @Test
    @DisplayName("a refresh reads each overview extras endpoint once, outside the repeated scan")
    void refreshReadsExtrasOnce() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        app.loadInitialData(runtime);
        requestCounts.clear();

        app.refreshActiveLevels();

        assertAll(
                            () -> assertEquals(1, requestCounts.getOrDefault("/api/v1/projects/pm-mcp-clients", 0)),
                            () -> assertEquals(1, requestCounts.getOrDefault(
                                                "/api/v1/projects/pm-mcp-clients/ended?page=1", 0)),
                            () -> assertEquals(1, requestCounts.getOrDefault("/api/v1/machine/needs-operator", 0))
        );
    }

    @Test
    @DisplayName("the production screen derives the needs, running and paused counts from the loaded overview")
    void headerCountsComeFromTheLoadedOverview() throws Exception {
        needsJson = """
                            {"page":1,"total_pages":1,"has_newer":false,"has_older":false,"total":4,
                             "items":[{"kind":"credential","link":"/api/v1/credentials/github",
                                       "since":"2026-10-20T09:00:00Z","blocks":"nothing"}]}
                            """;
        var detail = new ProjectDetailResponse("p1", "Project One",
                            List.of(new ActivePlanSummary("plan-1", "Run", "execute", "running", null,
                                                                    Instant.now(), Instant.now(), 0, 0, null, null, null, null, null,
                                                                    null, null, null, null, null, null, null, false),
                                                new ActivePlanSummary("plan-2", "Pause", "execute", "paused", null,
                                                                    Instant.now(), Instant.now(), 0, 0, null, null, null,
                                                                    null, null, null, null, null, null, null, null, null, false)),
                            List.of(), List.of(), null);
        var overview = new ProjectsOverviewLevel(List.of(), new NeedsOperatorPage(1, 1, false, false, 4,
                                                List.of(new NeedsOperatorItem(NeedsOperatorKind.CREDENTIAL, null, null, null, null,
                                                                    Instant.now(), "nothing"))),
                            null, null, List.of(detail), List.of());
        var counts = OverviewFullScreenApp.overviewHeaderCounts(overview);
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        app.loadInitialData(createContext(virtual).runtime(false));
        var screen = app.buildScreen();

        assertAll(
                            () -> assertEquals(4, counts[0]),
                            () -> assertEquals(1, counts[1]),
                            () -> assertEquals(1, counts[2]),
                            () -> assertEquals(4, screen.needsCount()),
                            () -> assertEquals(1, screen.runsCount()),
                            () -> assertEquals(1, screen.pausedCount(),
                                                "the plan that waits and is in no item of the list"),
                            () -> assertEquals(0, OverviewFullScreenApp.overviewHeaderCounts(null)[0])
        );
    }

    @Test
    @DisplayName("saveState persists view state across navigation levels")
    void saveState() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var context = createContext(virtual);
        var store = new OverviewStateStore(context.stateDirectory());
        var app = new OverviewFullScreenApp(context, virtual.terminal(), OverviewFullScreenApp.InitialSelection.DEFAULT, clock, store, context.noticeBuffer());
        var runtime = context.runtime(false);

        // Empty stack save
        app.saveState();
        assertTrue(store.read().isEmpty());

        // Overview level save
        app.loadInitialData(runtime);
        app.saveState();
        var savedOverview = store.read();
        assertTrue(savedOverview.isPresent());
        assertNull(savedOverview.get().projectId());

        // Project by plan save
        app.openProject(runtime, "pm-mcp-clients", false, null);
        app.saveState();
        var savedPlan = store.read();
        assertTrue(savedPlan.isPresent());
        assertEquals("pm-mcp-clients", savedPlan.get().projectId());
        assertEquals("plan", savedPlan.get().projectView());

        // Project by epic save
        app.openProject(runtime, "pm-mcp-clients", true, null);
        app.saveState();
        var savedEpic = store.read();
        assertTrue(savedEpic.isPresent());
        assertEquals("epic", savedEpic.get().projectView());
    }

    @Test
    @DisplayName("loadInitialData supports initial ended, initial project, and saved state")
    void loadInitialDataVariants() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var runtime = createContext(virtual).runtime(false);

        // Initial ended with project
        var endedApp = createApp(virtual, new OverviewFullScreenApp.InitialSelection("pm-mcp-clients", null, true));
        endedApp.loadInitialData(runtime);
        assertEquals(TuiLevel.Kind.ENDED, endedApp.stack().level().kind());

        // Initial ended without project (picks first project)
        var endedFirstApp = createApp(virtual, new OverviewFullScreenApp.InitialSelection(null, null, true));
        endedFirstApp.loadInitialData(runtime);
        assertEquals(TuiLevel.Kind.ENDED, endedFirstApp.stack().level().kind());

        // Initial project by epic
        var epicApp = createApp(virtual, new OverviewFullScreenApp.InitialSelection("pm-mcp-clients", "epic", false));
        epicApp.loadInitialData(runtime);
        assertEquals(TuiLevel.Kind.PROJECT_BY_EPIC, epicApp.stack().level().kind());

        // Saved state matching project
        var context = createContext(virtual);
        var store = new OverviewStateStore(context.stateDirectory());
        store.write(new OverviewSavedState("pm-mcp-clients", "plan", "pln-console-history", null, null, null));
        var savedApp = new OverviewFullScreenApp(context, virtual.terminal(), OverviewFullScreenApp.InitialSelection.DEFAULT, clock, store, context.noticeBuffer());
        savedApp.loadInitialData(runtime);
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, savedApp.stack().level().kind());
    }

    @Test
    @DisplayName("ended work opened without any project keeps its own rows after another project's was open above it")
    void endedWithoutProjectKeepsItsRows() throws Exception {
        projectsJson = "{\"projects\":[]}";
        var virtual = VirtualScreenTerminal.create(120, 30);
        var runtime = createContext(virtual).runtime(false);
        var app = createApp(virtual, new OverviewFullScreenApp.InitialSelection(null, null, true));
        app.loadInitialData(runtime);
        assertEquals(TuiLevel.Kind.ENDED, app.stack().level().kind());
        var before = lines(app);
        app.openEnded(runtime, "pm-mcp-clients");
        assertNotEquals(before, lines(app));
        var keys = app.keyHandler();
        keys.handle(TuiKeyAction.BACK);

        keys.handle(TuiKeyAction.HELP);

        assertEquals(before, lines(app));
        assertNull(app.currentProjectId());
    }

    @Test
    @DisplayName("keyHandler covers navigation, help, system views, and exit")
    void keyHandlerNavigationAndHelp() throws Exception {
        needsJson = THREE_NEEDS_JSON;
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        app.loadInitialData(runtime);
        var ran = new ArrayList<List<String>>();
        app.verbRunner(args -> {
            ran.add(List.of(args));
            return 0;
        });

        var handler = app.keyHandler();

        // Navigation: the headings of the groups are passed over
        assertSelected(app, handler, TuiKeyAction.FIRST, "Waiver plan");
        assertSelected(app, handler, TuiKeyAction.MOVE_DOWN, "Landing of the relay");
        assertSelected(app, handler, TuiKeyAction.MOVE_UP, "Waiver plan");
        assertSelected(app, handler, TuiKeyAction.PAGE_DOWN, "Console history of answers");
        assertSelected(app, handler, TuiKeyAction.PAGE_UP, "Waiver plan");
        assertSelected(app, handler, TuiKeyAction.LAST, "Console history of answers");

        // Help toggle on overview
        assertTrue(handler.handle(TuiKeyAction.HELP));
        assertTrue(app.stack().helpVisible());
        assertTrue(handler.handle(TuiKeyAction.BACK)); // back dismisses help
        assertFalse(app.stack().helpVisible());

        // Reports and System views
        assertTrue(handler.handle(TuiKeyAction.REPORTS));
        assertEquals(TuiLevel.Kind.REPORTS, app.stack().level().kind());
        assertTrue(handler.handle(TuiKeyAction.BACK));
        assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind());

        assertTrue(handler.handle(TuiKeyAction.SYSTEM));
        assertEquals(TuiLevel.Kind.SYSTEM, app.stack().level().kind());
        assertTrue(handler.handle(TuiKeyAction.BACK));
        assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind());

        // Reload reads the overview again
        requestCounts.clear();
        assertTrue(handler.handle(TuiKeyAction.RELOAD));
        assertEquals(1, requestCounts.getOrDefault("/api/v1/projects", 0), requestCounts.toString());

        // Waits runs the command of the selected row
        app.stack().select(rowOf(app, "Stalled epic"));
        assertTrue(handler.handle(TuiKeyAction.WAITS));
        assertEquals(List.of(List.of("epic", "epc-stalled")), ran);

        // Leave returns false
        assertFalse(handler.handle(TuiKeyAction.LEAVE));
    }

    private static void assertSelected(OverviewFullScreenApp app, TuiScreenDriver.KeyHandler handler,
                        TuiKeyAction key, String expected) {
        assertTrue(handler.handle(key), key + " keeps the view open");
        var selected = app.stack().selected();
        assertNotNull(selected, key.toString());
        assertTrue(selected.line().contains(expected), key + " selected " + selected.line() + "\n" + lines(app));
    }

    @Test
    @DisplayName("switching the project view with the help open replaces the level, never stacks a second one")
    void switchingTheViewWithHelpOpenKeepsTheDepth() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        app.loadInitialData(runtime);
        var handler = app.keyHandler();
        assertTrue(app.openProject(runtime, "pm-mcp-clients", false, null));
        var depth = app.stack().depth();
        assertTrue(handler.handle(TuiKeyAction.HELP));

        assertTrue(handler.handle(TuiKeyAction.SWITCH_VIEW));

        assertEquals(TuiLevel.Kind.PROJECT_BY_EPIC, app.stack().level().kind());
        assertEquals(depth, app.stack().depth());
    }

    @Test
    @DisplayName("keyHandler covers view switching, jump to epic, and drill-down")
    void keyHandlerViewsAndDrillDown() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        app.loadInitialData(runtime);

        var handler = app.keyHandler();

        // Open the project the fixture serves.
        assertTrue(app.openProject(runtime, "pm-mcp-clients", false, null));
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind());

        // Help toggle on project view
        assertTrue(handler.handle(TuiKeyAction.HELP));
        assertTrue(handler.handle(TuiKeyAction.HELP)); // toggle off

        // Switch view to epic
        assertTrue(handler.handle(TuiKeyAction.SWITCH_VIEW));
        assertEquals(TuiLevel.Kind.PROJECT_BY_EPIC, app.stack().level().kind());
        assertTrue(handler.handle(TuiKeyAction.SWITCH_VIEW));
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind());

        // Jump to epic from plan
        app.stack().first();
        app.stack().move(1); // select pln-overview-resource (which has epic epc-client-work)
        assertTrue(handler.handle(TuiKeyAction.EPIC));
        assertEquals(TuiLevel.Kind.PROJECT_BY_EPIC, app.stack().level().kind());

        // Switch back to plan
        assertTrue(handler.handle(TuiKeyAction.SWITCH_VIEW));

        // The fixture serves no process of this plan: Enter stays on the project and names the refusal
        // (coverage-fix: drillDownWorkItem refused plan; it opened a made-up plan level before).
        assertTrue(app.stack().select("pln-console-history"));
        assertTrue(handler.handle(TuiKeyAction.OPEN));
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind());
        assertEquals("\u2717 pln-console-history cannot be opened.",
                            app.buildScreen().status());
    }

    @Test
    @DisplayName("an ended plan whose process the runtime refuses opens nothing and names the refusal on the status line")
    void endedPlanRefusalIsNamed() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        app.loadInitialData(runtime);
        var handler = app.keyHandler();
        assertTrue(app.openProject(runtime, "pm-mcp-clients", false, null));
        assertTrue(handler.handle(TuiKeyAction.ENDED));
        app.stack().select("pln-relay-drops");

        assertTrue(handler.handle(TuiKeyAction.OPEN));

        assertEquals(TuiLevel.Kind.ENDED, app.stack().level().kind());
        assertEquals("\u2717 pln-relay-drops cannot be opened.", app.buildScreen().status());
    }

    @Test
    @DisplayName("keyHandler covers ended work navigation and filtering")
    void keyHandlerEndedWork() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        app.loadInitialData(runtime);

        var handler = app.keyHandler();

        // Open the project the fixture serves.
        assertTrue(app.openProject(runtime, "pm-mcp-clients", false, null));
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind());

        // Open ended level from project
        assertTrue(handler.handle(TuiKeyAction.ENDED));
        assertEquals(TuiLevel.Kind.ENDED, app.stack().level().kind());

        // Help on ended level
        assertTrue(handler.handle(TuiKeyAction.HELP));
        assertTrue(handler.handle(TuiKeyAction.HELP));

        // Filter and clear filter via BACK
        handler.filter("relay");
        assertEquals("relay", app.stack().filter());
        assertTrue(handler.handle(TuiKeyAction.BACK));
        assertEquals("", app.stack().filter());

        // Back to project, then back to overview
        assertTrue(handler.handle(TuiKeyAction.BACK));
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind());
        assertTrue(handler.handle(TuiKeyAction.BACK));
        assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind());

        // Open ended level from the overview root (the first enrolled project).
        assertTrue(handler.handle(TuiKeyAction.ENDED));
        assertEquals(TuiLevel.Kind.ENDED, app.stack().level().kind());
        assertTrue(handler.handle(TuiKeyAction.BACK));
        assertEquals(TuiLevel.Kind.OVERVIEW, app.stack().level().kind());
    }

    @Test
    @DisplayName("jumpToPlanEpic restores popped level model via refreshPoppedLevel")
    void jumpsRestorePoppedLevelModel() throws Exception {
        var virtual = VirtualScreenTerminal.create(120, 30);
        var app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
        var runtime = createContext(virtual).runtime(false);
        app.loadInitialData(runtime);
        var handler = app.keyHandler();

        // 1. Open project pm-mcp-clients in epic view (PROJECT_BY_EPIC)
        assertTrue(app.openProject(runtime, "pm-mcp-clients", true, null));
        assertEquals(TuiLevel.Kind.PROJECT_BY_EPIC, app.stack().level().kind());

        // 2. Open plan pln-overview-resource
        assertTrue(app.openPlan(runtime, "pln-overview-resource", null));
        assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind());

        // 3. Jump to plan project (key 'p') pushes PROJECT_BY_PLAN
        assertTrue(handler.handle(TuiKeyAction.PROJECT));
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind());

        // 4. Back to PLAN
        assertTrue(handler.handle(TuiKeyAction.BACK));
        assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind());

        // 5. Jump to epic (key 'e') pops back to PROJECT_BY_EPIC and calls refreshPoppedLevel()
        assertTrue(handler.handle(TuiKeyAction.EPIC));
        assertEquals(TuiLevel.Kind.PROJECT_BY_EPIC, app.stack().level().kind());
        assertEquals("pm-mcp-clients", app.stack().level().id());
        assertFalse(app.stack().rows().isEmpty(), "restored PROJECT_BY_EPIC must carry project rows");

        // 6. Switching view from PROJECT_BY_EPIC must switch to PROJECT_BY_PLAN
        assertTrue(handler.handle(TuiKeyAction.SWITCH_VIEW));
        assertEquals(TuiLevel.Kind.PROJECT_BY_PLAN, app.stack().level().kind());
        assertEquals("pm-mcp-clients", app.stack().level().id());
        assertFalse(app.stack().rows().isEmpty(), "restored PROJECT_BY_PLAN must carry project rows");
    }

    @Nested
    @DisplayName("the activity of a worker is live while its level is shown")
    class LiveActivity {

        private static final String ACTIVITY_PATH = "/api/v1/plans/pln-live/tasks/TASK-003/activity";
        /** The stream of the level: it is opened at the position of the one entry the first read holds. */
        private static final String STREAM_PATH = ACTIVITY_PATH + "/events?cursor=1";
        private static final String PROCESS_JSON = """
                            {"plan_id":"pln-live","title":"Live plan",
                             "project":{"project_id":"pm-mcp-clients","display_name":"pm-mcp-clients"},
                             "current_phase":"execute","phase_state":"running","duration_seconds":60,
                             "nodes":[
                               {"node_id":"execute","title":"phase execute","kind":"phase","state":"running",
                                "sub_nodes":[
                                  {"node_id":"execute.work","title":"execute.work","kind":"tasks","state":"running",
                                   "leaf_tasks":[
                                     {"task_id":"TASK-003","role":"implement","harness":"claude","model":"sonnet",
                                      "attempt":1,"status":"running","duration_seconds":60,"tokens_so_far":100}]}]}],
                             "current_position_path":["execute","execute.work","TASK-003"]}
                            """;
        /** The frame that makes the fixture end the stream it is sent on. */
        private static final String END_OF_STREAM = "end-of-stream";

        /** The frames the fixture sends on the open activity stream: the event and its data. */
        private final BlockingQueue<String[]> frames = new LinkedBlockingQueue<>();
        private final AtomicInteger streamsOpened = new AtomicInteger();
        /** Counted down when a write to the stream fails, which is what a closed stream answers. */
        private final CountDownLatch streamClosed = new CountDownLatch(1);
        private volatile String activityJson = "";
        private volatile int activityStatus = 200;
        private volatile boolean streamServed = true;

        private String first;
        private String second;
        private String third;
        private OverviewFullScreenApp app;

        @BeforeEach
        void serveTheLivePlan() {
            first = "first " + Generators.letterStrings(6, 12).next();
            second = "second " + Generators.letterStrings(6, 12).next();
            third = "third " + Generators.letterStrings(6, 12).next();
            activityJson = ActivityKindsFixture.activity("", text(1, first));
            liveRoutes = this::serve;
        }

        @AfterEach
        void stopTheApp() {
            if (app != null) {
                app.stop();
            }
        }

        private void serve(FakeRuntimeServer.Request request, FakeRuntimeServer.Response response) throws IOException {
            var path = request.target();
            if ("/api/v1/plans/pln-live/process".equals(path)) {
                response.json(200, PROCESS_JSON);
            } else if (ACTIVITY_PATH.equals(path)) {
                response.json(activityStatus, activityJson);
            } else if (streamServed && path.startsWith(ACTIVITY_PATH + "/events")) {
                streamFrames(response);
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        }

        private void streamFrames(FakeRuntimeServer.Response response) throws IOException {
            try (var stream = response.events(200)) {
                streamsOpened.incrementAndGet();
                var frame = frames.take();
                while (!END_OF_STREAM.equals(frame[0])) {
                    stream.send(frame[0], frame[1]);
                    frame = frames.take();
                }
            } catch (IOException _) {
                streamClosed.countDown();
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
            }
        }

        private static String text(int seq, String words) {
            return ActivityKindsFixture.entry(seq, "14:0" + seq + ":00", "harness", "text",
                                "\"text\":\"" + words + "\"");
        }

        private void send(String event, String data) {
            frames.add(new String[]{event, data});
        }

        /** Opens the plan's view on the task's activity, as {@code Enter} on the task's row does. */
        private TuiScreenDriver.KeyHandler openTheActivity() throws IOException {
            var virtual = VirtualScreenTerminal.create(120, 30);
            app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
            var runtime = createContext(virtual).runtime(false);
            app.loadInitialData(runtime);
            assertTrue(app.openPlan(runtime, "pln-live", null));
            var keys = app.keyHandler();
            assertTrue(app.stack().select("task:TASK-003"), () -> String.valueOf(app.stack().rows()));
            assertTrue(keys.handle(TuiKeyAction.OPEN));
            assertEquals(TuiLevel.Kind.PLAN_ACTIVITY, app.stack().level().kind());
            // The level reads once more when the connection of its stream opens.
            await("the read after the connection", () -> requestCounts.getOrDefault(ACTIVITY_PATH, 0) == 2);
            return keys;
        }

        private List<String> entryTexts() {
            return app.stack().rows().stream().map(TuiRow::line).filter(line -> line.contains("wrote"))
                                .map(line -> line.substring(line.indexOf("wrote") + "wrote".length()).strip()).toList();
        }

        @Test
        @DisplayName("the stream is opened at the last position the level holds, never from the start of the journal")
        void opensTheStreamAtThePositionHeld() throws Exception {
            openTheActivity();

            assertAll(
                                () -> assertEquals(1, streamsOpened.get()),
                                () -> assertEquals(1, requestCounts.get(STREAM_PATH)),
                                () -> assertNull(requestCounts.get(ACTIVITY_PATH + "/events")));
        }

        @Test
        @DisplayName("an entry the stream sends after the level opened is drawn without a key press")
        void drawsAnEntryOfTheStream() throws Exception {
            openTheActivity();
            assertEquals(List.of(first), entryTexts());

            send("activity", text(2, second));

            await("the entry of the stream", () -> entryTexts().equals(List.of(first, second)));
            assertAll(
                                () -> assertEquals(2, requestCounts.get(ACTIVITY_PATH), "the entry is added, not read"),
                                () -> assertEquals(1, streamsOpened.get()));
        }

        @Test
        @DisplayName("an entry the list holds, and an event that is no entry, draw nothing")
        void dropsAKnownEntryAndWhatIsNoEntry() throws Exception {
            openTheActivity();

            send("activity", text(1, first));
            send("activity", "no entry");
            send("ping", "{}");
            send("activity", text(2, second));

            await("the next entry", () -> entryTexts().equals(List.of(first, second)));
            assertEquals(2, requestCounts.get(ACTIVITY_PATH));
        }

        @Test
        @DisplayName("leaving the level closes the stream")
        void leavingClosesTheStream() throws Exception {
            var keys = openTheActivity();
            send("activity", text(2, second));
            await("the entry of the stream", () -> entryTexts().contains(second));

            assertTrue(keys.handle(TuiKeyAction.BACK));
            assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind());

            // A write to a stream the client closed fails on the write that learns of it, which need
            // not be the first one: the fixture is given frames until one fails.
            var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            boolean closed = false;
            while (!closed && System.nanoTime() < deadline) {
                send("activity", text(3, third));
                closed = streamClosed.await(20, TimeUnit.MILLISECONDS);
            }

            assertTrue(closed, "the stream stayed open after the level was left");
            assertEquals(1, streamsOpened.get());
            assertFalse(entryTexts().contains(third));
        }

        @Test
        @DisplayName("reset leads to one new read of the activity")
        void resetReadsOnce() throws Exception {
            openTheActivity();
            activityJson = ActivityKindsFixture.activity("", text(1, first), text(2, second));

            send("reset", "{\"event\":\"reset\"}");

            await("the read after reset", () -> entryTexts().equals(List.of(first, second)));
            send("activity", text(3, third));
            await("the entry after the read", () -> entryTexts().equals(List.of(first, second, third)));
            assertAll(
                                () -> assertEquals(3, requestCounts.get(ACTIVITY_PATH)),
                                () -> assertEquals(1, streamsOpened.get(), "the read opens no second stream"));
        }

        @Test
        @DisplayName("an entry whose position jumps past the next one leads to one new read")
        void aJumpOfThePositionReadsOnce() throws Exception {
            openTheActivity();
            activityJson = ActivityKindsFixture.activity("", text(1, first), text(2, second), text(3, third));

            send("activity", text(3, third));

            await("the read after the jump", () -> entryTexts().equals(List.of(first, second, third)));
            assertEquals(3, requestCounts.get(ACTIVITY_PATH));
        }

        @Test
        @DisplayName("the entry that showed the jump is kept once when the read does not hold it yet")
        void keepsTheEntryOfTheJump() throws Exception {
            openTheActivity();
            activityJson = ActivityKindsFixture.activity("", text(1, first), text(2, second));

            send("activity", text(3, third));

            await("the read after the jump", () -> entryTexts().equals(List.of(first, second, third)));
            assertEquals(3, requestCounts.get(ACTIVITY_PATH));
        }

        @Test
        @DisplayName("an entry of the stream leaves the selection where the operator put it")
        void keepsTheSelection() throws Exception {
            var keys = openTheActivity();
            send("activity", text(2, second));
            await("the second entry", () -> entryTexts().equals(List.of(first, second)));
            assertTrue(keys.handle(TuiKeyAction.FIRST));
            var chosen = app.stack().selected().id();

            send("activity", text(3, third));

            await("the entry of the stream", () -> entryTexts().size() == 3);
            assertEquals(chosen, app.stack().selected().id());
        }

        /**
         * Opens the activity with six entries, selects the second and answers the next read without
         * the entries before the first one left.
         *
         * @param firstLeft the position of the first entry the journal still holds
         * @param expected  what the line of the selected row holds after the read
         */
        private void awaitHighlightAfterTheJournalGaveUp(int firstLeft, String expected) throws Exception {
            var words = Generators.letterStrings(6, 12).next();
            var entries = IntStream.rangeClosed(1, 6).mapToObj(seq -> text(seq, seq == 2 ? second : "entry " + seq + " " + words))
                                .toList();
            activityJson = ActivityKindsFixture.activity("", entries.toArray(String[]::new));
            openTheActivity();
            // The read after the connection may still be on its way to the rows. A key selects under the
            // monitor of the view; without it the rows of that read could put the selection back.
            synchronized (app) {
                var chosen = app.stack().rows().stream().filter(row -> row.line().contains(second)).findFirst().orElseThrow();
                assertTrue(app.stack().select(chosen.id()));
            }
            var left = entries.subList(firstLeft - 1, entries.size());
            activityJson = ActivityKindsFixture.activity("", left.toArray(String[]::new));

            send("reset", "{\"event\":\"reset\"}");

            await("the read after reset, with the highlight on " + expected, () -> entryTexts().size() == left.size()
                                && Objects.requireNonNull(app.stack().selected()).line().contains(expected));
        }

        @Test
        @DisplayName("the highlight stays on its entry when a read answers without the oldest entries")
        void keepsTheHighlightOnItsEntry() throws Exception {
            awaitHighlightAfterTheJournalGaveUp(2, second);
        }

        @Test
        @DisplayName("the highlight goes to the nearest entry left when its entry is gone")
        void movesTheHighlightToTheNearestEntry() throws Exception {
            awaitHighlightAfterTheJournalGaveUp(4, "entry 4");
        }

        @Test
        @DisplayName("an entry of the stream is followed while the last row is selected")
        void followsAtTheTail() throws Exception {
            openTheActivity();
            var tail = app.stack().selected().id();

            send("activity", text(2, second));

            await("the entry of the stream", () -> entryTexts().equals(List.of(first, second)));
            assertAll(
                                () -> assertNotEquals(tail, app.stack().selected().id()),
                                () -> assertEquals(app.stack().rows().getLast().id(), app.stack().selected().id()));
        }

        @Test
        @DisplayName("a stream the runtime ended is opened again, and the activity is read again")
        void reconnectsAndReadsAgain() throws Exception {
            openTheActivity();
            activityJson = ActivityKindsFixture.activity("", text(1, first), text(2, second));

            send(END_OF_STREAM, "");

            await("the second stream", () -> streamsOpened.get() == 2);
            await("the read after the reconnect", () -> entryTexts().equals(List.of(first, second)));
            assertEquals(3, requestCounts.get(ACTIVITY_PATH));
        }

        @Test
        @DisplayName("a read that fails after a jump leaves the entry out, and the next entry leads to the read again")
        void triesAFailedReadAgain() throws Exception {
            openTheActivity();
            var fourth = "fourth " + Generators.letterStrings(6, 12).next();
            activityStatus = 503;

            send("activity", text(3, third));

            await("the failed read", () -> requestCounts.get(ACTIVITY_PATH) == 3);
            assertEquals(List.of(first), entryTexts(), "the entry of the jump stays out while the gap is not read");
            activityStatus = 200;
            activityJson = ActivityKindsFixture.activity("", text(1, first), text(2, second), text(3, third));
            send("activity", text(4, fourth));

            await("the read after the next entry", () -> entryTexts().equals(List.of(first, second, third, fourth)));
            assertEquals(4, requestCounts.get(ACTIVITY_PATH));
        }

        @Test
        @DisplayName("an entry the stream delivered is kept by a read that was answered before it")
        void keepsAnEntryAboveTheAnswer() throws Exception {
            openTheActivity();
            send("activity", text(2, second));
            await("the entry of the stream", () -> entryTexts().equals(List.of(first, second)));

            // The fixture still answers the read with the first entry alone.
            send("reset", "{\"event\":\"reset\"}");

            await("the read after reset", () -> requestCounts.get(ACTIVITY_PATH) == 3);
            send("activity", text(3, third));
            await("the entry after the read", () -> entryTexts().equals(List.of(first, second, third)));
            assertEquals(3, requestCounts.get(ACTIVITY_PATH), "the kept entry leaves no jump to read for");
        }

        @Test
        @DisplayName("a runtime that serves no stream is asked for it once, whatever keys follow on the level")
        void asksOnceForAStreamThatIsNotServed() throws Exception {
            streamServed = false;
            var virtual = VirtualScreenTerminal.create(120, 30);
            app = createApp(virtual, OverviewFullScreenApp.InitialSelection.DEFAULT);
            var runtime = createContext(virtual).runtime(false);
            app.loadInitialData(runtime);
            assertTrue(app.openPlan(runtime, "pln-live", null));
            var keys = app.keyHandler();
            assertTrue(app.stack().select("task:TASK-003"));
            assertTrue(keys.handle(TuiKeyAction.OPEN));
            await("the request of the stream", () -> requestCounts.getOrDefault(STREAM_PATH, 0) == 1);

            keys.handle(TuiKeyAction.FIRST);
            keys.handle(TuiKeyAction.LAST);
            keys.handle(TuiKeyAction.FIRST);

            assertAll(
                                () -> assertEquals(1, requestCounts.get(STREAM_PATH)),
                                () -> assertEquals(1, requestCounts.get(ACTIVITY_PATH), "no stream, no read beside the first"),
                                () -> assertEquals(List.of(first), entryTexts()));
        }
    }

    @Nested
    @DisplayName("the activity of a worker of the mock runtime")
    class LiveActivityOfTheMock {

        @Test
        @DisplayName("the entry the mock sends when the stream opens is drawn without a key press")
        void drawsTheEntryOfTheMock() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.PLAN_VIEW);
                 var virtual = VirtualScreenTerminal.create(120, 30)) {
                var env = new HashMap<>(runtime.environment());
                env.put("LANG", "en_US.UTF-8");
                var context = new OperatorContext(env, runtime.base().getParent(), true, ClientEnvironment.capture(env),
                                    virtual::terminal, null);
                var app = new OverviewFullScreenApp(context, virtual.terminal(),
                                    OverviewFullScreenApp.InitialSelection.DEFAULT, clock,
                                    new OverviewStateStore(context.stateDirectory()), context.noticeBuffer());
                try {
                    var client = context.runtime(false);
                    app.loadInitialData(client);
                    assertTrue(app.openPlan(client, "fix-relay", null));
                    var keys = app.keyHandler();
                    assertTrue(app.stack().select("task:TASK-003"), () -> String.valueOf(app.stack().rows()));
                    assertTrue(keys.handle(TuiKeyAction.OPEN));

                    // No count is taken before the wait: the stream is open by now and its entry may
                    // stand already.
                    awaitRows(app, "Analyzing module dependencies...");
                    assertEquals(1, rowsOf(app).stream()
                                                            .filter(line -> line.contains("Analyzing module dependencies...")).count(),
                                        "the entry of the stream stands once");

                    assertTrue(keys.handle(TuiKeyAction.BACK));
                    assertEquals(TuiLevel.Kind.PLAN, app.stack().level().kind());
                } finally {
                    app.stop();
                }
            }
        }

        private void awaitRows(OverviewFullScreenApp app, String text) {
            var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (rowsOf(app).stream().noneMatch(line -> line.contains(text)) && System.nanoTime() < deadline) {
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(10));
            }
            assertTrue(rowsOf(app).stream().anyMatch(line -> line.contains(text)), () -> String.valueOf(rowsOf(app)));
        }

        private static List<String> rowsOf(OverviewFullScreenApp app) {
            return app.stack().rows().stream().map(TuiRow::line).toList();
        }
    }
}

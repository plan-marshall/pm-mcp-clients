/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import org.jline.terminal.Terminal;

import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.overview.OverviewFullScreenApp;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("SystemFullScreenTest (VirtualScreenTerminal)")
@EnabledOnOs({OS.MAC, OS.LINUX})
@Isolated
class SystemFullScreenTest {

    private static final String STATUS_JSON = """
                        {"status":"ready","version":"0.9.1","listener":"unix"}
                        """;

    private static final String STATUS_DRAINING_THREE = """
                        {"version":"0.9.1","state":"draining","drain_remaining_count":3}
                        """;

    /** What the status says is left while it drains: the event names none of it. */
    private static final String STATUS_DRAINING_TWO_NAMED = """
                        {"version":"0.9.1","state":"draining","drain_remaining_count":2,
                         "drain_remaining_items":["build of fix-relay","task of relay-docs"]}
                        """;

    private static final String STATUS_DRAINING_FIVE = """
                        {"version":"0.9.1","state":"draining","drain_remaining_count":5}
                        """;

    private static final String STATUS_RUNNING = """
                        {"version":"0.9.1","state":"running"}
                        """;

    private static final String PROJECTS_JSON = """
                        {
                          "projects": [
                            {
                              "project_id": "pm-mcp-clients",
                              "display_name": "pm-mcp-clients",
                              "active_plans_count": 2,
                              "active_epics_count": 1,
                              "needs_operator_count": 0,
                              "setup_needs_operator": false
                            }
                          ]
                        }
                        """;

    private static final String SYSTEM_JSON = """
                        {
                          "runtime": {
                            "version": "0.9.1",
                            "build": "2026-10-02 (a1b2c3d)",
                            "started_at": "today 08:14",
                            "uptime_seconds": 22320,
                            "heap_used_bytes": 432013312,
                            "heap_max_bytes": 1073741824,
                            "resident_memory_bytes": 713031680,
                            "cpu_percent": 4.0,
                            "machine_store_bytes": 2469606195,
                            "disk_free_bytes": 40802189312,
                            "measured_at": "13:40",
                            "socket_listener": true,
                            "loopback_listener": "127.0.0.1:7420",
                            "network_listener": "192.168.1.20:7421",
                            "paired_devices_count": 2,
                            "relays_behind_count": 0,
                            "newer_version": "0.10.0",
                            "newer_version_date": "2026-10-16",
                            "newer_version_checked_at": "today 08:14",
                            "release_notes_link": "/api/v1/system/release-notes?version=0.10.0",
                            "upgrade_supported": true
                          },
                          "work": {
                            "plans_by_state": {"running": 3, "waiting_for_you": 1, "held": 1, "paused": 2},
                            "epics_by_state": {"running": 1, "waiting_for_you": 1},
                            "tasks_running": 4,
                            "tasks_queued": 6,
                            "active_projects_count": 3,
                            "recovering_projects": []
                          },
                          "workers": [
                            {"role": "planner", "harness": "claude", "model": "opus-4.5", "state": "busy",
                             "current_plan_title": "fix-relay"},
                            {"role": "implementer", "harness": "claude", "model": "sonnet-4.5", "state": "idle"}
                          ],
                          "jobs": {
                            "build": {"slots_used": 1, "slots_total": 2, "queued": 1},
                            "test": {"slots_used": 0, "slots_total": 1, "queued": 0},
                            "locks_held": 3
                          },
                          "models": [
                            {"harness_and_model": "claude:opus-4.5", "role": "planner", "calls_count": 42,
                             "tokens_total": 2020000, "tokens_in": 1900000, "tokens_out": 120000,
                             "errors_count": 0, "retries_count": 1, "is_floor": false, "unmeasured_calls": 0},
                            {"harness_and_model": "claude:sonnet-4.5", "role": "implementer", "calls_count": 118,
                             "tokens_total": 3610000, "tokens_in": 3200000, "tokens_out": 410000,
                             "errors_count": 0, "retries_count": 0, "is_floor": false, "unmeasured_calls": 0},
                            {"harness_and_model": "codex:gpt-5", "role": "implementer", "calls_count": 12,
                             "tokens_total": 0, "tokens_in": 0, "tokens_out": 0,
                             "errors_count": 1, "retries_count": 0, "is_floor": true, "unmeasured_calls": 12}
                          ],
                          "cleanup": {
                            "plans_count": 12, "epics_count": 2, "logs_count": 40, "reports_count": 5,
                            "projects_count": 1, "freed_bytes": 1932735283, "kept_for_good_count": 4,
                            "last_sweep_at": "today 03:00", "next_check_at": "tomorrow 03:00"
                          },
                          "window": "hour"
                        }
                        """;

    private RuntimeFixture fixture;
    private final Clock clock = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);
    private final List<String> systemTargets = Collections.synchronizedList(new ArrayList<>());
    private final AtomicReference<FakeRuntimeServer.EventStream> activeStream = new AtomicReference<>();
    private final AtomicReference<String> statusBody = new AtomicReference<>(STATUS_JSON);
    private final AtomicInteger statusCode = new AtomicInteger(200);
    private final AtomicInteger systemCode = new AtomicInteger(200);
    private final AtomicInteger statusReads = new AtomicInteger();

    @BeforeEach
    void setUp() throws IOException {
        systemTargets.clear();
        activeStream.set(null);
        statusBody.set(STATUS_JSON);
        statusCode.set(200);
        systemCode.set(200);
        statusReads.set(0);
        fixture = RuntimeFixture.create();
        writeLiveRecord();
        fixture.writeToken("test-token");
        fixture.start((request, response) -> {
            var path = request.target();
            if ("/api/v1/status".equals(path)) {
                statusReads.incrementAndGet();
                response.json(statusCode.get(), statusBody.get());
            } else if ("/api/v1/projects".equals(path)) {
                response.json(200, PROJECTS_JSON);
            } else if (path.startsWith("/api/v1/system")) {
                systemTargets.add(path);
                response.json(systemCode.get(), SYSTEM_JSON);
            } else if ("/api/v1/reports".equals(path)) {
                response.json(200, "{\"items\":[],\"unread_count\":0,\"has_older\":false,\"older_count\":0}");
            } else if ("/api/v1/events".equals(path)) {
                activeStream.set(response.openEvents(200));
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });
    }

    /** Sends one event on the stream the view holds open, once it has opened it. */
    private void sendEvent(String name, String data) throws IOException, InterruptedException {
        await(() -> activeStream.get() != null);
        activeStream.get().send(name, data);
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
        return new OperatorContext(env, fixture.base().getParent(), true, ClientEnvironment.capture(env),
                            virtual::terminal, null);
    }

    private OverviewFullScreenApp createApp(OperatorContext context, VirtualScreenTerminal virtual) {
        return new OverviewFullScreenApp(context, virtual.terminal(), OverviewFullScreenApp.InitialSelection.DEFAULT,
                            clock, new OverviewStateStore(context.stateDirectory()), new ConsoleNoticeBuffer());
    }

    private static void delay(long millis) {
        LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(millis));
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        var deadline = System.nanoTime() + 5_000_000_000L;
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                fail("the view did not reach the expected state in time");
            }
            delay(20L);
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
        }
    }

    private static void join(Thread thread) throws InterruptedException {
        thread.join(5_000L);
        assertFalse(thread.isAlive(), "the driver did not leave the view");
    }

    private static int indexOf(String[] tokens, String value) {
        for (int index = 0; index < tokens.length; index++) {
            if (tokens[index].equals(value)) {
                return index;
            }
        }
        return -1;
    }

    private static boolean shows(VirtualScreenTerminal virtual, String text) {
        return virtual.screen().lines().stream().anyMatch(line -> line.contains(text));
    }

    private static String selectedRow(VirtualScreenTerminal virtual) {
        return virtual.screen().lines().stream().filter(line -> line.startsWith("\u203a")).findFirst().orElse("");
    }

    /** Starts the view and opens the system level with {@code S}. */
    private Thread startAndOpenSystem(VirtualScreenTerminal virtual, OverviewFullScreenApp app)
                        throws InterruptedException {
        var thread = new Thread(() -> {
            try {
                app.run(new PrintWriter(new StringWriter()));
            } catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
        });
        thread.start();
        await(() -> virtual.alternateScreenActive() && shows(virtual, "What needs you"));
        virtual.typeUntil("S", () -> shows(virtual, "System \u00b7 pm-mcpd 0.9.1"));
        return thread;
    }

    @Test
    @DisplayName("S opens the six figures with the runtime's header and the keys of the view")
    void opensTheSystemView() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var thread = startAndOpenSystem(virtual, createApp(context, virtual));

            await(() -> shows(virtual, "Runtime   running since today 08:14"));
            await(() -> shows(virtual, "Work      plans  3 running"));
            await(() -> shows(virtual, "Workers   2 \u00b7 1 busy \u00b7 1 idle"));
            await(() -> shows(virtual, "Jobs      locks  3 held"));
            await(() -> shows(virtual, "Models    Last hour"));
            await(() -> shows(virtual, "Cleanup   due: 12 plans"));
            await(() -> shows(virtual,
                                "\u2191\u2193 move   Enter open   a actions   ? help   q leave   w window   b by role   p per project"));

            assertTrue(shows(virtual, "memory 412 MB in use of 1 GB"), virtual.screen().lines().toString());
            assertTrue(systemTargets.stream().anyMatch(target -> target.contains("window=hour")),
                                systemTargets.toString());

            virtual.type("q");
            join(thread);
        }
    }

    @ParameterizedTest(name = "worker row at {0} columns")
    @ValueSource(ints = {160, 120, 100, 80})
    @DisplayName("the worker row draws role, harness, model, state and plan in the design's order")
    void workerRowUsesTheGridOrder(int columns) throws Exception {
        try (var virtual = VirtualScreenTerminal.create(columns, 30)) {
            var context = createContext(virtual);
            var thread = startAndOpenSystem(virtual, createApp(context, virtual));

            await(() -> selectedRow(virtual).contains("Runtime"));
            virtual.typeUntil("jj", () -> selectedRow(virtual).contains("Workers"));
            virtual.typeUntil("\r", () -> shows(virtual, "\u00b7 Workers"));
            await(() -> virtual.screen().lines().stream()
                                .anyMatch(candidate -> candidate.contains("planner")
                                                    && candidate.contains("claude")
                                                    && candidate.contains("busy")
                                                    && candidate.contains("fix-relay")));

            var line = virtual.screen().lines().stream()
                                .filter(candidate -> candidate.contains("planner")
                                                    && candidate.contains("claude")
                                                    && candidate.contains("busy")
                                                    && candidate.contains("fix-relay"))
                                .findFirst().orElseThrow();
            var tokens = line.trim().split("\\s+");
            var start = indexOf(tokens, "planner");
            assertAll(
                                () -> assertTrue(start >= 0, line),
                                () -> assertEquals("claude", tokens[start + 1], line),
                                () -> assertEquals("opus-4.5", tokens[start + 2], line),
                                () -> assertEquals("busy", tokens[start + 3], line),
                                () -> assertEquals("fix-relay", tokens[start + 4], line));

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("w cycles the window, b the grouping, and both stay in overview.json")
    void cyclesTheWindowAndGrouping() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var thread = startAndOpenSystem(virtual, createApp(context, virtual));

            virtual.typeUntil("w", () -> shows(virtual, "Models    Today"));
            await(() -> systemTargets.stream().anyMatch(target -> target.contains("window=today")));

            virtual.typeUntil("w", () -> shows(virtual, "Models    7 days"));
            await(() -> systemTargets.stream().anyMatch(target -> target.contains("window=7d")));

            virtual.typeUntil("b", () -> shows(virtual, "b by model"));
            await(() -> shows(virtual, "planner"));

            // Leaving from the overview, not from the system level, must keep the choice too.
            virtual.typeUntil("\u001b", () -> shows(virtual, "What needs you"));
            virtual.type("q");
            join(thread);
        }

        var store = new OverviewStateStore(createContext(VirtualScreenTerminal.create(120, 30)).stateDirectory());
        var saved = store.read().orElseThrow();
        assertEquals("7d", saved.systemWindow());
        assertEquals("role", saved.systemGroupBy());
    }

    @Test
    @DisplayName("p shows one project's figures and offers all projects again")
    void togglesPerProject() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var thread = startAndOpenSystem(virtual, createApp(context, virtual));

            virtual.typeUntil("p", () -> shows(virtual, "System \u00b7 pm-mcpd 0.9.1 \u00b7 pm-mcp-clients"));
            await(() -> shows(virtual, "p all projects"));
            await(() -> systemTargets.stream()
                                .anyMatch(target -> target.contains("project=pm-mcp-clients")));

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("Enter follows a figure into its section and Esc returns")
    void drillsDownIntoASection() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var thread = startAndOpenSystem(virtual, createApp(context, virtual));

            await(() -> selectedRow(virtual).contains("Runtime"));
            virtual.typeUntil("jj", () -> selectedRow(virtual).contains("Workers"));
            virtual.typeUntil("\r", () -> shows(virtual, "System \u00b7 pm-mcpd 0.9.1 \u00b7 Workers"));
            await(() -> shows(virtual, "planner"));

            virtual.typeUntil("\u001b", () -> !shows(virtual, "\u00b7 Workers"));

            await(() -> selectedRow(virtual).contains("Workers"));
            virtual.typeUntil("j", () -> selectedRow(virtual).contains("Jobs"));
            virtual.typeUntil("\r", () -> shows(virtual, "\u00b7 Jobs"));
            await(() -> shows(virtual, "locks  3 held"));
            await(() -> shows(virtual, "build  1 of 2 slots \u00b7 1 queued"));
            await(() -> shows(virtual, "test  0 of 1 slot"));

            virtual.typeUntil("jj", () -> selectedRow(virtual).contains("locks"));
            virtual.typeUntil("\r", () -> shows(virtual, "\u00b7 Locks"));

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("while the runtime drains, the progress line below the header names what the status says is left")
    void showsTheDrainingLine() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var thread = startAndOpenSystem(virtual, createApp(context, virtual));

            statusBody.set(STATUS_DRAINING_TWO_NAMED);
            sendEvent("runtime.draining", "{\"asked_by\":\"operator\",\"withdrawable\":true,\"then\":\"exit\"}");

            await(() -> shows(virtual, "Stopping when what runs is done"));
            await(() -> shows(virtual, "2 left: build of fix-relay, task of relay-docs"));

            virtual.type("q");
            join(thread);
        }
    }

    @ParameterizedTest(name = "a status that moves to {0} replaces the event's line")
    @CsvSource(delimiter = '|', value = {
                        "stopping | {\"version\":\"0.9.1\",\"state\":\"stopping\"}",
                        "upgrading | {\"version\":\"0.9.1\",\"state\":\"upgrading\",\"upgrade_step\":\"install\"}",
                        "stopped | {\"version\":\"0.9.1\",\"state\":\"stopped\"}"
    })
    @DisplayName("a status that moves past draining replaces the event's line")
    void theDrainingLineGivesWayToTheStatus(String expectedState, String status) throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var thread = startAndOpenSystem(virtual, createApp(context, virtual));

            statusBody.set(STATUS_DRAINING_TWO_NAMED);
            sendEvent("runtime.draining", "{\"asked_by\":\"operator\",\"withdrawable\":true,\"then\":\"exit\"}");
            await(() -> shows(virtual, "Stopping when what runs is done"));

            statusBody.set(status);
            sendEvent("system.metrics", "{}");
            await(() -> shows(virtual, expectedState));

            assertFalse(shows(virtual, "Stopping when what runs is done"),
                                virtual.screen().lines().toString());

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("a opens the runtime's acts")
    void opensTheRuntimeActions() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var thread = startAndOpenSystem(virtual, createApp(context, virtual));

            virtual.typeUntil("a", () -> shows(virtual, "Stop\u2026"));
            assertTrue(shows(virtual, "Restart\u2026"), virtual.screen().lines().toString());
            assertTrue(shows(virtual, "Upgrade\u2026"), virtual.screen().lines().toString());

            virtual.typeUntil("\u001b", () -> !shows(virtual, "Stop\u2026"));

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("at 80 columns the details are drawn, below them ? shows them")
    void respectsTheWidthThresholds() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(80, 24)) {
            var context = createContext(virtual);
            var thread = startAndOpenSystem(virtual, createApp(context, virtual));

            await(() -> shows(virtual, "memory 412 MB in use of 1 GB"));

            virtual.type("q");
            join(thread);
        }

        try (var virtual = VirtualScreenTerminal.create(70, 24)) {
            var context = createContext(virtual);
            var thread = startAndOpenSystem(virtual, createApp(context, virtual));

            await(() -> shows(virtual, "Runtime running since"));
            assertFalse(shows(virtual, "memory 412 MB"), virtual.screen().lines().toString());

            virtual.typeUntil("?", () -> shows(virtual, "memory 412 MB in use of 1 GB"));

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("below 60 columns system prints the too-narrow line and the snapshot")
    void fallsBackBelowSixtyColumns() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(50, 20)) {
            var context = createContext(virtual);
            context.setConsoleActive(true);
            var out = new StringWriter();
            var err = new StringWriter();

            var exit = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "system");

            assertEquals(0, exit);
            // The terminal is 50 columns wide, so the writer of printed lines breaks the sentence.
            assertTrue(TestText.unwrapped(err.toString()).contains("needs 60 columns, this terminal has 50"),
                                err.toString());
            assertTrue(out.toString().contains("Runtime"), out.toString());
            assertTrue(out.toString().contains("System"), out.toString());
        }
    }

    @Test
    @DisplayName("80x19 is too short for system: names the reason and prints the snapshot")
    void fallsBackBelowTwentyRows() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(80, 19)) {
            var context = createContext(virtual);
            context.setConsoleActive(true);
            var out = new StringWriter();
            var err = new StringWriter();

            var exit = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "system");

            assertEquals(0, exit);
            assertTrue(err.toString().contains("too small"), err.toString());
            assertTrue(out.toString().contains("Runtime"), out.toString());
            assertTrue(out.toString().contains("System"), out.toString());
        }
    }

    @Test
    @DisplayName("system --project in the console opens the view of that project")
    void keepsTheProjectOfTheConsoleOption() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            context.setConsoleActive(true);
            var out = new StringWriter();
            var thread = new Thread(() -> PmOperator.execute(context, new PrintWriter(out),
                                new PrintWriter(new StringWriter()), "system", "--project", "pm-mcp-clients"));
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && shows(virtual, "System \u00b7 pm-mcpd 0.9.1 \u00b7 pm-mcp-clients"));
            await(() -> systemTargets.stream()
                                .anyMatch(target -> target.contains("project=pm-mcp-clients")));

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("system in the console opens the view and q leaves it")
    void opensFromTheConsole() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            context.setConsoleActive(true);
            var out = new StringWriter();
            var thread = new Thread(() -> PmOperator.execute(context, new PrintWriter(out),
                                new PrintWriter(new StringWriter()), "system"));
            thread.start();
            await(() -> virtual.alternateScreenActive() && shows(virtual, "System \u00b7 pm-mcpd 0.9.1"));

            virtual.type("q");
            join(thread);
            assertFalse(virtual.alternateScreenActive());
        }
    }

    @Test
    @DisplayName("an interrupted runtime act ends the system verb with 130 and restores the terminal")
    void runtimeActInterruptEndsTheVerb() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            context.setConsoleActive(true);
            var out = new StringWriter();
            var code = new AtomicInteger(-1);
            var thread = new Thread(() -> code.set(PmOperator.execute(context, new PrintWriter(out),
                                new PrintWriter(new StringWriter()), "system")));
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && shows(virtual, "System \u00b7 pm-mcpd 0.9.1"));
            virtual.typeUntil("a", () -> shows(virtual, "Stop\u2026"));
            virtual.typeUntil("s", () -> out.toString().contains("Stop the runtime?"));

            var deadline = System.nanoTime() + 5_000_000_000L;
            while (thread.isAlive() && System.nanoTime() < deadline) {
                virtual.terminal().raise(Terminal.Signal.INT);
                delay(20L);
            }
            join(thread);

            assertEquals(StartPrompt.EXIT_INTERRUPTED, code.get(), out.toString());
            assertFalse(virtual.alternateScreenActive());
            assertTrue(virtual.screen().cursorVisible(), "the cursor stays hidden");
            assertEquals(1, virtual.screen().alternation().exits(),
                                "exit_ca_mode is sent once, not again by the restore");
        }
    }

    @Test
    @DisplayName("a failed system read still draws the status line from the status body")
    void aFailedSystemReadKeepsTheStatusLine() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            // PmOperator.execute(..., "system") is the direct-verb path; the console flag only
            // makes the verb draw on this test's virtual terminal instead of the provider's.
            context.setConsoleActive(true);
            var out = new StringWriter();
            var thread = new Thread(() -> PmOperator.execute(context, new PrintWriter(out),
                                new PrintWriter(new StringWriter()), "system"));
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && shows(virtual, "System \u00b7 pm-mcpd 0.9.1"));

            systemCode.set(500);
            statusBody.set(STATUS_DRAINING_FIVE);
            var readsBefore = systemTargets.size();
            virtual.typeUntil("r", () -> systemTargets.size() > readsBefore);
            await(() -> shows(virtual, "draining \u00b7 5 left"));

            assertEquals(500, systemCode.get(), "the view really read the failing snapshot");
            virtual.type("q");
            join(thread);
        }
    }

    @Nested
    @DisplayName("the lifecycle line of the full-screen system view")
    class LifecycleLine {

        @Test
        @DisplayName("a status read replaces the line the status wrote")
        void aStatusReadReplacesTheLineTheStatusWrote() throws Exception {
            statusBody.set(STATUS_DRAINING_THREE);
            try (var virtual = VirtualScreenTerminal.create(120, 30)) {
                var context = createContext(virtual);
                var thread = startAndOpenSystem(virtual, createApp(context, virtual));
                await(() -> shows(virtual, "draining \u00b7 3 left"));

                statusBody.set(STATUS_DRAINING_FIVE);
                virtual.typeUntil("r", () -> shows(virtual, "draining \u00b7 5 left"));
                assertFalse(shows(virtual, "3 left"), virtual.screen().lines().toString());

                virtual.type("q");
                join(thread);
            }
        }

        @Test
        @DisplayName("the line of a drain names what the status says is left and who the event says asked")
        void theDrainLineNamesWhatIsLeftAndWhoAsked() throws Exception {
            try (var virtual = VirtualScreenTerminal.create(120, 30)) {
                var context = createContext(virtual);
                var thread = startAndOpenSystem(virtual, createApp(context, virtual));
                statusBody.set(STATUS_DRAINING_TWO_NAMED);

                sendEvent("runtime.draining", "{\"asked_by\":\"signal\",\"withdrawable\":false,\"then\":\"exit\"}");

                await(() -> shows(virtual,
                                    "Stopping when what runs is done \u00b7 2 left: build of fix-relay, task of relay-docs"
                                                        + " \u00b7 by a signal"));

                virtual.type("q");
                join(thread);
            }
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"operator,asked in a client", "signal,by a signal", "service_manager,by the service manager"})
        @DisplayName("a drain whose status cannot be read shows the plain line with who the event says asked")
        void aDrainWithoutAReadableStatusShowsThePlainLine(String askedBy, String asked) throws Exception {
            try (var virtual = VirtualScreenTerminal.create(120, 30)) {
                var context = createContext(virtual);
                var thread = startAndOpenSystem(virtual, createApp(context, virtual));
                statusCode.set(500);

                sendEvent("runtime.draining",
                                    "{\"asked_by\":\"" + askedBy + "\",\"withdrawable\":false,\"then\":\"exit\"}");

                await(() -> shows(virtual, "draining \u00b7 " + asked));

                virtual.type("q");
                join(thread);
            }
        }

        @Test
        @DisplayName("a status read after the event follows the status: the line is never older than the last read")
        void aStatusReadAfterTheEventFollowsTheStatus() throws Exception {
            try (var virtual = VirtualScreenTerminal.create(120, 30)) {
                var context = createContext(virtual);
                var thread = startAndOpenSystem(virtual, createApp(context, virtual));
                statusBody.set(STATUS_DRAINING_TWO_NAMED);
                sendEvent("runtime.draining", "{\"asked_by\":\"operator\",\"withdrawable\":true,\"then\":\"exit\"}");
                await(() -> shows(virtual, "2 left: build of fix-relay, task of relay-docs \u00b7 asked in a client"));

                statusBody.set(STATUS_DRAINING_FIVE);
                virtual.typeUntil("r", () -> shows(virtual, "draining \u00b7 5 left \u00b7 asked in a client"));

                assertFalse(shows(virtual, "2 left"), virtual.screen().lines().toString());

                virtual.type("q");
                join(thread);
            }
        }

        @Test
        @DisplayName("a status read clears the line once the runtime runs again")
        void aStatusReadClearsTheLineOnceTheRuntimeRunsAgain() throws Exception {
            statusBody.set(STATUS_DRAINING_THREE);
            try (var virtual = VirtualScreenTerminal.create(120, 30)) {
                var context = createContext(virtual);
                var thread = startAndOpenSystem(virtual, createApp(context, virtual));
                await(() -> shows(virtual, "draining \u00b7 3 left"));

                statusBody.set(STATUS_RUNNING);
                virtual.typeUntil("r", () -> !shows(virtual, "draining \u00b7 3 left"));

                virtual.type("q");
                join(thread);
            }
        }

        @Test
        @DisplayName("a failed status read leaves the line as it is")
        void aFailedStatusReadLeavesTheLine() throws Exception {
            statusBody.set(STATUS_DRAINING_THREE);
            try (var virtual = VirtualScreenTerminal.create(120, 30)) {
                var context = createContext(virtual);
                var thread = startAndOpenSystem(virtual, createApp(context, virtual));
                await(() -> shows(virtual, "draining \u00b7 3 left"));

                statusCode.set(500);
                var reads = statusReads.get();
                var snapshots = systemTargets.size();
                virtual.typeUntil("r", () -> statusReads.get() > reads);
                await(() -> systemTargets.size() > snapshots);
                // The move proves that a frame was drawn after the read, so the line below is not the old one.
                virtual.typeUntil("j", () -> !selectedRow(virtual).contains("Runtime"));
                assertTrue(shows(virtual, "draining \u00b7 3 left"), virtual.screen().lines().toString());

                virtual.type("q");
                join(thread);
            }
        }
    }
}

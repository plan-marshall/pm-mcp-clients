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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.overview.OverviewFullScreenApp;
import de.planmarshall.operator.tui.TuiScreenDriver;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("OverviewFullScreenTest (VirtualScreenTerminal)")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class OverviewFullScreenTest {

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
                              "project_id": "pm-mcp-core",
                              "display_name": "pm-mcp-core",
                              "active_plans_count": 2,
                              "active_epics_count": 0,
                              "needs_operator_count": 0,
                              "needs_operator_summary": null,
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
                            },
                            {
                              "plan_id": "pln-message-catalogue",
                              "title": "Message catalogue",
                              "current_phase": "outline",
                              "phase_state": "pausing",
                              "epic_id": "epc-client-work",
                              "epic_title": "client work",
                              "off_track_signal": "repeating"
                            }
                          ],
                          "epics": [
                            {
                              "epic_id": "epc-client-work",
                              "title": "client work",
                              "running_plans_count": 2,
                              "staged_plans_count": 3,
                              "plans": [
                                {
                                  "plan_id": "pln-overview-resource",
                                  "title": "Overview resource of the runtime",
                                  "current_phase": "execute",
                                  "phase_state": "running",
                                  "tasks_done": 7,
                                  "tasks_total": 12
                                },
                                {
                                  "plan_id": "pln-message-catalogue",
                                  "title": "Message catalogue",
                                  "current_phase": "outline",
                                  "phase_state": "pausing",
                                  "off_track_signal": "repeating"
                                }
                              ]
                            }
                          ],
                          "alongside_landings": [
                            {
                              "unit": "remediation.ci-failure",
                              "state": "failed",
                              "kind": "unit",
                              "hold_kind": "landing_failed"
                            },
                            {
                              "state": "running",
                              "count": 2,
                              "kind": "removal"
                            }
                          ]
                        }
                        """;

    private static final String DETAIL_CORE_JSON = """
                        {
                          "project_id": "pm-mcp-core",
                          "display_name": "pm-mcp-core",
                          "plans": [
                            {
                              "plan_id": "pln-session-log",
                              "title": "Session log and generations",
                              "current_phase": "execute",
                              "phase_state": "running",
                              "pull_request_number": 198,
                              "pull_request_url": "https://github.com/plan-marshall/pm-mcp-core/pull/198"
                            }
                          ],
                          "epics": [],
                          "alongside_landings": []
                        }
                        """;

    private static final String ENDED_CLIENTS_PAGE1_JSON = """
                        {
                          "project_id": "pm-mcp-clients",
                          "page": 1,
                          "total_pages": 2,
                          "has_newer": false,
                          "has_older": true,
                          "items": [
                            {
                              "item_id": "pln-relay-drops",
                              "kind": "plan",
                              "title": "Relay drops events on reconnect",
                              "outcome": "merged",
                              "ended_at": "2026-10-14T10:00:00Z",
                              "pull_request_number": 211,
                              "pull_request_url": "https://github.com/plan-marshall/pm-mcp-clients/pull/211"
                            },
                            {
                              "item_id": "epc-bootstrap",
                              "kind": "epic",
                              "title": "client bootstrap",
                              "terminal_reason": "completed",
                              "ended_at": "2026-10-02T10:00:00Z"
                            }
                          ]
                        }
                        """;

    private static final String ENDED_CLIENTS_PAGE2_JSON = """
                        {
                          "project_id": "pm-mcp-clients",
                          "page": 2,
                          "total_pages": 2,
                          "has_newer": true,
                          "has_older": false,
                          "items": [
                            {
                              "item_id": "pln-page-2",
                              "kind": "plan",
                              "title": "Page 2 plan",
                              "outcome": "merged",
                              "ended_at": "2026-10-01T10:00:00Z"
                            }
                          ]
                        }
                        """;

    // The process of the project's first plan, which Enter on its row opens as the plan view.
    private static final String CONSOLE_HISTORY_PROCESS_JSON = """
                        {"plan_id":"pln-console-history","title":"Console history of answers",
                          "project":{"project_id":"pm-mcp-clients","display_name":"pm-mcp-clients"},
                          "current_phase":"refine","phase_state":"waiting_for_you","duration_seconds":600,
                          "needs_operator":true,
                          "tokens_so_far":{"total":0,"input":0,"output":0,"floor":false,
                            "tasks_total":0,"tasks_measured":0,"none_yet":true,"not_measured":false},
                          "nodes":[
                            {"node_id":"init","title":"phase init","kind":"phase","state":"done",
                             "duration_seconds":60},
                            {"node_id":"refine","title":"phase refine","kind":"phase",
                             "state":"waiting_for_operator","duration_seconds":540,
                             "waits_for":"your decision"}],
                          "current_position_path":["refine"]}
                        """;

    private RuntimeFixture fixture;
    private FakeRuntimeServer server;
    private final Clock clock = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneOffset.UTC);
    private final AtomicReference<FakeRuntimeServer.EventStream> activeStream = new AtomicReference<>();
    /** What the runtime serves for the project; a test changes it before it sends an event. */
    private final AtomicReference<String> clientsDetail = new AtomicReference<>(DETAIL_CLIENTS_JSON);

    @BeforeEach
    void setUp() throws IOException {
        activeStream.set(null);
        fixture = RuntimeFixture.create();
        writeLiveRecord();
        fixture.writeToken("test-token");
        setupServer();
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

    private void setupServer() throws IOException {
        server = fixture.start((request, response) -> {
            var path = request.target();
            if ("/api/v1/status".equals(path) || path.startsWith("/api/v1/status?")) {
                response.json(200, STATUS_JSON);
            } else if ("/api/v1/projects".equals(path)) {
                response.json(200, PROJECTS_JSON);
            } else if ("/api/v1/projects/pm-mcp-clients".equals(path)) {
                response.json(200, clientsDetail.get());
            } else if ("/api/v1/projects/pm-mcp-core".equals(path)) {
                response.json(200, DETAIL_CORE_JSON);
            } else if ("/api/v1/projects/plan-marshall".equals(path)) {
                response.json(200, "{\"project_id\":\"plan-marshall\",\"display_name\":\"plan-marshall\",\"plans\":[],\"epics\":[],\"alongside_landings\":[]}");
            } else if (path.startsWith("/api/v1/projects/pm-mcp-clients/ended")) {
                if (path.contains("page=2")) {
                    response.json(200, ENDED_CLIENTS_PAGE2_JSON);
                } else {
                    response.json(200, ENDED_CLIENTS_PAGE1_JSON);
                }
            } else if ("/api/v1/plans/pln-console-history/process".equals(path)) {
                response.json(200, CONSOLE_HISTORY_PROCESS_JSON);
            } else if ("/api/v1/reports".equals(path)) {
                response.json(200, "{\"unread_count\":3,\"items\":[]}");
            } else if ("/api/v1/events".equals(path)) {
                var stream = response.openEvents(200);
                activeStream.set(stream);
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });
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

    /** @return how often the runtime was asked for a target that begins with the prefix */
    private long reads(String prefix) {
        return server.requests().stream().filter(request -> request.target().startsWith(prefix)).count();
    }

    /** Types {@code r} and waits until the runtime was asked for the target again. */
    private void reload(VirtualScreenTerminal virtual, String prefix) throws InterruptedException {
        var before = reads(prefix);
        virtual.typeUntil("r", () -> reads(prefix) > before);
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        // A shared runner under load draws a frame slower than a workstation: the bound is generous
        // so that a redraw is waited out rather than read as a lost keystroke.
        var deadline = System.nanoTime() + 15_000_000_000L;
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                fail("the view did not reach the expected state in time");
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20L));
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
        }
    }

    private static void join(Thread thread) throws InterruptedException {
        thread.join(5_000L);
        assertFalse(thread.isAlive(), "the driver did not leave the view");
    }

    @Test
    @DisplayName("projects overview renders header, selection, attention badges and footer keys at 120x30")
    void shouldRenderProjectsOverviewLayout() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(), OverviewFullScreenApp.InitialSelection.DEFAULT, clock,
                                new OverviewStateStore(context.stateDirectory()),
                                new ConsoleNoticeBuffer());

            virtual.type("q");
            var out = new StringWriter();
            var result = app.run(new PrintWriter(out));

            assertEquals(TuiScreenDriver.Result.LEFT, result);
            var screen = virtual.screen();
            assertFalse(screen.alternateScreenActive());
            assertEquals(1, screen.alternation().entries());
            assertEquals(1, screen.alternation().exits());

            var output = virtual.rawOutput();
            assertTrue(output.contains("What needs you"), output);
            assertTrue(output.contains("Runs now"), output);
            assertTrue(output.contains("Overview resource of the runtime"), output);
            assertTrue(output.contains("Session log and generations"), output);
            assertTrue(output.contains("Message catalogue"), output);
        }
    }

    @Test
    @DisplayName("navigation: Enter to project, Tab toggles by-epic, e jumps to epic, Esc pops back")
    void shouldNavigateEnterTabAndJumpToEpic() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(),
                                new OverviewFullScreenApp.InitialSelection("pm-mcp-clients", "plan", false), clock,
                                new OverviewStateStore(context.stateDirectory()),
                                new ConsoleNoticeBuffer());

            var out = new StringWriter();
            var thread = new Thread(() -> {
                try {
                    app.run(new PrintWriter(out));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by plan")));

            // 1. Tab to switch to by epic
            virtual.typeUntil("\t", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by epic")));

            // 2. Tab to switch back to by plan
            virtual.typeUntil("\t", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by plan")));

            // 3. Move down to second plan (pln-overview-resource, belongs to epc-client-work)
            virtual.typeUntil("j",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u203a") && l.contains("Overview resource")));

            // 4. Press 'e' -> jumps to parent epic in by epic view!
            virtual.typeUntil("e", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by epic"))
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("client work")));

            // 5. Press Esc -> returns to the overview root
            virtual.typeUntil("\u001b",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("What needs you")));

            // 6. Exit with q
            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("filtering: / filter prompt filters rows, Esc clears filter")
    void shouldFilterAndClearWithEsc() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(), OverviewFullScreenApp.InitialSelection.DEFAULT, clock,
                                new OverviewStateStore(context.stateDirectory()),
                                new ConsoleNoticeBuffer());

            var out = new StringWriter();
            var thread = new Thread(() -> {
                try {
                    app.run(new PrintWriter(out));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("What needs you")));

            // Type / then "resource\r": the filter is one line of the prompt, read to the Enter, so the
            // whole line is written at once and the filtered state awaited with the class's bound.
            // The snapshot that satisfied the wait is the one asserted: a second read can catch a
            // later partial redraw of the terminal.
            virtual.type("/resource\r");
            var filtered = new AtomicReference<List<String>>();
            await(() -> {
                var screen = virtual.screen();
                if (!screen.alternateScreenActive()) {
                    return false;
                }
                var lines = screen.lines();
                if (lines.stream().anyMatch(l -> l.contains("Overview resource"))
                                    && lines.stream().noneMatch(l -> l.contains("Message catalogue"))) {
                    filtered.set(lines);
                    return true;
                }
                return false;
            });

            // Assert filtered: the matching run is visible and the others are not
            var filteredLines = filtered.get();
            assertNotNull(filteredLines);
            assertTrue(filteredLines.stream().anyMatch(l -> l.contains("Overview resource")));
            assertFalse(filteredLines.stream().anyMatch(l -> l.contains("Message catalogue")));

            // Press Esc to clear filter
            virtual.typeUntil("\u001b",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("Message catalogue")));

            // Exit with q
            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("ended work: E opens ended work level and scroll triggers auto-pagination")
    void shouldOpenEndedWorkAndPaginate() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(), OverviewFullScreenApp.InitialSelection.DEFAULT, clock,
                                new OverviewStateStore(context.stateDirectory()),
                                new ConsoleNoticeBuffer());

            var out = new StringWriter();
            var thread = new Thread(() -> {
                try {
                    app.run(new PrintWriter(out));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("What needs you")));

            // Press E -> opens EndedWorkLevel
            virtual.typeUntil("E", () -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("Ended work")));

            assertTrue(virtual.screen().lines().stream().anyMatch(l -> l.contains("Relay drops events on reconnect")));

            // Press G -> jumps to bottom, triggering pagination to load page 2
            virtual.typeUntil("G", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("Page 2 plan")));

            // Press Esc -> pops back to the overview root
            virtual.typeUntil("\u001b",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("What needs you")));

            // Exit with q
            virtual.type("q");
            join(thread);
        }
    }

    @ParameterizedTest(name = "ended work at {0} columns")
    @ValueSource(ints = {160, 120, 100, 80})
    @DisplayName("the ended row draws the outcome in the state cell, the kind and title, and the facts")
    void endedWorkRowUsesTheGrid(int columns) throws Exception {
        try (var virtual = VirtualScreenTerminal.create(columns, 30)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(),
                                OverviewFullScreenApp.InitialSelection.DEFAULT, clock,
                                new OverviewStateStore(context.stateDirectory()), new ConsoleNoticeBuffer());
            var thread = new Thread(() -> {
                try {
                    app.run(new PrintWriter(new StringWriter()));
                } catch (IOException exception) {
                    throw new RuntimeException(exception);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(line -> line.contains("What needs you")));

            virtual.typeUntil("E", () -> virtual.screen().lines().stream()
                                .anyMatch(line -> line.contains("Relay drops events on reconnect")));

            var line = virtual.screen().lines().stream()
                                .filter(candidate -> candidate.contains("Relay drops events on reconnect"))
                                .findFirst().orElseThrow();
            assertTrue(line.contains("Relay drops events"), line);
            if (columns >= 100) {
                var tokens = line.trim().split("\\s+");
                assertAll(
                                    () -> assertTrue(indexOf(tokens, "merged") >= 0, line),
                                    () -> assertTrue(indexOf(tokens, "merged") < indexOf(tokens, "plan"), line),
                                    () -> assertTrue(indexOf(tokens, "plan") < indexOf(tokens, "#211"), line));
            }

            virtual.type("q");
            join(thread);
        }
    }

    private static int indexOf(String[] tokens, String value) {
        for (int index = 0; index < tokens.length; index++) {
            if (tokens[index].equals(value)) {
                return index;
            }
        }
        return -1;
    }

    @Test
    @DisplayName("responsive widths: 80x24 hides detail lines (? shows them); 50x20 falls back to status tree")
    void shouldRespectWidthThresholds() throws Exception {
        // 1. 80x24: detail lines hidden until ? is typed
        try (var virtual = VirtualScreenTerminal.create(80, 24)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(), new OverviewFullScreenApp.InitialSelection("pm-mcp-clients", "plan", false), clock,
                                new OverviewStateStore(context.stateDirectory()),
                                new ConsoleNoticeBuffer());

            var out = new StringWriter();
            var thread = new Thread(() -> {
                try {
                    app.run(new PrintWriter(out));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("Console history of answers")));

            // Move to second plan: pln-overview-resource (which has PR #214)
            virtual.typeUntil("j",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u203a") && l.contains("Overview resource")));

            // Before ?: PR URL not in screen lines
            assertFalse(virtual.screen().lines().stream().anyMatch(l -> l.contains("https://")));
            assertFalse(virtual.screen().lines().stream().anyMatch(l -> l.contains("Esc close")));

            // Type ? to show help/details
            virtual.typeUntil("?", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("Esc close"))
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("https://")));

            // Type ? to hide help
            virtual.typeUntil("?", () -> virtual.screen().lines().stream()
                                .noneMatch(l -> l.contains("Esc close") || l.contains("https://")));

            // Type q to exit
            virtual.type("q");
            join(thread);
        }

        // 2. 50x20: too narrow! Names the reason on stderr and prints the status tree
        try (var virtual = VirtualScreenTerminal.create(50, 20)) {
            var context = createContext(virtual);
            var out = new StringWriter();
            var err = new StringWriter();
            int exitCode = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "plans");

            assertEquals(0, exitCode);
            // The terminal is 50 columns wide, so the writer of printed lines breaks the sentence.
            assertTrue(TestText.unwrapped(err.toString()).contains("needs 60 columns, this terminal has 50"),
                                "expected the too-narrow reason; err=" + err);
            assertTrue(out.toString().contains("pm-mcp-clients"),
                                "expected status tree output; out=" + out);
        }
    }

    @Test
    @DisplayName("80x19 is too short for plans: names the reason and prints the status tree")
    void shouldFallBackToStatusTreeWhenTooShort() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(80, 19)) {
            var context = createContext(virtual);
            var out = new StringWriter();
            var err = new StringWriter();
            int exitCode = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "plans");

            assertEquals(0, exitCode);
            assertTrue(err.toString().contains("too small"), "expected the too-small reason; err=" + err);
            assertTrue(out.toString().contains("pm-mcp-clients"), "expected status tree output; out=" + out);
        }
    }

    @Test
    @DisplayName("live SSE update preserves selection by plan ID")
    void shouldPreserveSelectionOnLiveSseUpdate() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(), new OverviewFullScreenApp.InitialSelection("pm-mcp-clients", "plan", false), clock,
                                new OverviewStateStore(context.stateDirectory()),
                                new ConsoleNoticeBuffer());

            var out = new StringWriter();
            var thread = new Thread(() -> {
                try {
                    app.run(new PrintWriter(out));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("Console history of answers")));

            // Move to second plan: pln-overview-resource
            virtual.typeUntil("j",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u203a") && l.contains("Overview resource")));

            // The plan the runtime serves only now, above the selected one, proves that the events were
            // applied, and moves the selected row, so a selection kept by its place would leave it.
            var added = "Plan " + Generators.letterStrings(8, 16).next();
            clientsDetail.set(DETAIL_CLIENTS_JSON.replaceFirst("\"plans\": \\[", "\"plans\": [{\"plan_id\":\"pln-added\","
                                + "\"title\":\"" + added + "\",\"current_phase\":\"refine\","
                                + "\"phase_state\":\"waiting_for_you\",\"needs_operator_kind\":\"decision\","
                                + "\"needs_operator_count\":1},"));
            await(() -> activeStream.get() != null);
            var stream = activeStream.get();
            var scope = "\"scope\":{\"kind\":\"plan\",\"id\":\"pln-console-history\"}";
            stream.send("decision.opened", "{" + scope + ",\"address\":\"pln-console-history/Q-1\",\"revision\":1}");
            stream.send("report.sent", "{\"report_id\":\"rep-1\",\"kind\":\"plan.ended\","
                                + "\"from\":{\"project_id\":\"pm-mcp-clients\"}}");
            stream.send("hold.opened", "{" + scope + ",\"hold_id\":\"h-1\",\"kind\":\"stalled\"}");
            stream.send("phase.changed", "{\"plan_id\":\"pln-console-history\",\"phase\":\"execute\"}");
            await(() -> virtual.screen().lines().stream().anyMatch(l -> l.contains(added)));

            // Selection remains on Overview resource
            assertTrue(virtual.screen().lines().stream().anyMatch(l -> l.contains("\u203a") && l.contains("Overview resource")));

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("persists saved state to overview.json with 0600 permissions and restores on reopen")
    void shouldPersistAndRestoreOverviewState() throws Exception {
        var contextForPath = createContext(VirtualScreenTerminal.create(120, 30));
        var stateFile = contextForPath.stateDirectory().overviewFile();
        Files.deleteIfExists(stateFile);

        // Run 1: navigate to pm-mcp-clients, toggle by epic, exit with q
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var thread = new Thread(() -> {
                PmOperator.execute(context, new PrintWriter(new StringWriter()), new PrintWriter(new StringWriter()),
                                    "plans", "--project", "pm-mcp-clients");
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by plan")));

            virtual.typeUntil("\t", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by epic")));

            virtual.type("q");
            join(thread);
        }

        assertTrue(Files.exists(stateFile), "overview.json should exist");
        var perms = Files.getPosixFilePermissions(stateFile);
        assertEquals(PosixFilePermissions.fromString("rw-------"), perms, "overview.json permissions must be 0600");

        var store = new OverviewStateStore(contextForPath.stateDirectory());
        var saved = store.read().orElseThrow();
        assertEquals("pm-mcp-clients", saved.projectId());
        assertEquals("epic", saved.projectView());

        // Run 2: start plans with no args; should open directly at pm-mcp-clients by epic
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var thread = new Thread(() -> {
                PmOperator.execute(context, new PrintWriter(new StringWriter()), new PrintWriter(new StringWriter()), "plans");
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by epic")));

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("notice buffer is drained and printed to out on exit")
    void shouldDrainNoticeBufferOnExit() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var noticeBuffer = new ConsoleNoticeBuffer();
            noticeBuffer.activate();
            noticeBuffer.hold(ConsoleNoticeBuffer.Category.DECISION, 1);
            noticeBuffer.holdLine("Decision requested: approve PR");

            var app = new OverviewFullScreenApp(context, virtual.terminal(), OverviewFullScreenApp.InitialSelection.DEFAULT, clock,
                                new OverviewStateStore(context.stateDirectory()),
                                noticeBuffer);

            virtual.type("q");
            var out = new StringWriter();
            var result = app.run(new PrintWriter(out));

            assertEquals(TuiScreenDriver.Result.LEFT, result);
            var outText = out.toString();
            assertTrue(outText.contains("While the overview was open"), outText);
            assertTrue(outText.contains("Decision requested: approve PR"), outText);
        }
    }

    @Test
    @DisplayName("reports and system views can be opened and popped back")
    void shouldOpenReportsAndSystemAndReturn() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(), OverviewFullScreenApp.InitialSelection.DEFAULT, clock,
                                new OverviewStateStore(context.stateDirectory()),
                                new ConsoleNoticeBuffer());

            var out = new StringWriter();
            var thread = new Thread(() -> {
                try {
                    app.run(new PrintWriter(out));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("What needs you")));

            // Press 'R' for reports
            virtual.typeUntil("R", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("Reports")));

            // Press Esc to return
            virtual.typeUntil("\u001b",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("What needs you")));

            // Press 'S' for system
            virtual.typeUntil("S", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("System")));

            // Press Esc to return
            virtual.typeUntil("\u001b",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("What needs you")));

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("help toggle, plan drill down, and r, which reads the level again, work across views")
    void shouldToggleHelpDrillDownAndRefresh() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(),
                                new OverviewFullScreenApp.InitialSelection("pm-mcp-clients", "plan", false), clock,
                                new OverviewStateStore(context.stateDirectory()),
                                new ConsoleNoticeBuffer());

            var out = new StringWriter();
            var thread = new Thread(() -> {
                try {
                    app.run(new PrintWriter(out));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by plan")));

            // Toggle help with '?'
            virtual.typeUntil("?", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("Esc close")));

            // Hide help with '?'
            virtual.typeUntil("?", () -> virtual.screen().lines().stream().noneMatch(l -> l.contains("Esc close")));

            // Drill down into first plan with Enter: the plan view of the served process, with the
            // node that waits for the operator
            virtual.typeUntil("\r",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("Console history of answers"))
                                                    && virtual.screen().lines().stream().anyMatch(l -> l.contains("your decision")));

            // Return with Esc
            virtual.typeUntil("\u001b", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by plan")));

            // Open ended work with 'E'
            virtual.typeUntil("E",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("Relay drops events on reconnect")));

            // Read the ended view again with 'r'
            reload(virtual, "/api/v1/projects/pm-mcp-clients/ended");

            // Return to project view
            virtual.typeUntil("\u001b", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by plan")));

            // Read the project view again with 'r': it shows what the runtime serves now
            var renamed = "Plan " + Generators.letterStrings(8, 16).next();
            clientsDetail.set(DETAIL_CLIENTS_JSON.replace("Message catalogue", renamed));
            virtual.typeUntil("r", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains(renamed)));

            // Return to the overview root
            virtual.typeUntil("\u001b",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("What needs you")));

            // Read the overview again with 'r'
            reload(virtual, "/api/v1/projects");

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("open ended work directly from projects overview and navigate with vim keys")
    void shouldOpenEndedFromOverviewAndUseVimKeys() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(), OverviewFullScreenApp.InitialSelection.DEFAULT, clock,
                                new OverviewStateStore(context.stateDirectory()),
                                new ConsoleNoticeBuffer());

            var out = new StringWriter();
            var thread = new Thread(() -> {
                try {
                    app.run(new PrintWriter(out));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("What needs you")));

            // Open ended work directly from overview with 'E'
            virtual.typeUntil("E",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("Relay drops events on reconnect")));

            // Return with Esc to the overview root
            virtual.typeUntil("\u001b",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("What needs you"))
                                                    && virtual.screen().lines().stream().noneMatch(l -> l.contains("Relay drops events on reconnect")));

            virtual.type("q");
            join(thread);
        }
    }

    @Test
    @DisplayName("supports direct project startup with by-epic and direct ended startup")
    void shouldSupportDirectProjectAndEndedStartup() throws Exception {
        // 1. Direct project startup with by-epic (depth == 1)
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(),
                                new OverviewFullScreenApp.InitialSelection("pm-mcp-clients", "epic", false), clock,
                                new OverviewStateStore(context.stateDirectory()),
                                new ConsoleNoticeBuffer());

            var out = new StringWriter();
            var thread = new Thread(() -> {
                try {
                    app.run(new PrintWriter(out));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by epic")));

            // Switch view with Tab at depth 1 (replaceRoot)
            virtual.typeUntil("\t", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by plan")));

            // Move to plan with epic and jump to epic at depth 1 (replaceRoot)
            virtual.typeUntil("j",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u203a") && l.contains("Overview resource")));
            virtual.typeUntil("e", () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("\u00b7 by epic")));

            virtual.type("q");
            join(thread);
        }

        // 2. Direct ended startup (loadInitialEnded)
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = createContext(virtual);
            var app = new OverviewFullScreenApp(context, virtual.terminal(),
                                new OverviewFullScreenApp.InitialSelection("pm-mcp-clients", null, true), clock,
                                new OverviewStateStore(context.stateDirectory()),
                                new ConsoleNoticeBuffer());

            var out = new StringWriter();
            var thread = new Thread(() -> {
                try {
                    app.run(new PrintWriter(out));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            thread.start();
            await(() -> virtual.alternateScreenActive()
                                && virtual.screen().lines().stream().anyMatch(l -> l.contains("Relay drops events on reconnect")));

            virtual.typeUntil("\u001b",
                                () -> virtual.screen().lines().stream().anyMatch(l -> l.contains("What needs you")));

            virtual.type("q");
            join(thread);
        }
    }
}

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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.EntryResource;
import de.planmarshall.api.start.SourceKind;
import de.planmarshall.api.start.SourceKindOffer;
import de.planmarshall.api.start.SourceResource;
import de.planmarshall.api.start.SourceState;
import de.planmarshall.api.start.SourceTrust;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

@DisplayName("OverviewCommandTest (pm-operator status and plans)")
@EnabledOnOs({OS.MAC, OS.LINUX})
class OverviewCommandTest {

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
                              "phase_state": "waiting",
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
                            },
                            {
                              "state": "running",
                              "kind": "unit"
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
                            },
                            {
                              "plan_id": "pln-profile-loader",
                              "title": "Profile loader",
                              "current_phase": "finalize",
                              "phase_state": "paused"
                            }
                          ],
                          "epics": [],
                          "alongside_landings": []
                        }
                        """;

    private static final String DETAIL_PLAN_MARSHALL_JSON = """
                        {
                          "project_id": "plan-marshall",
                          "display_name": "plan-marshall",
                          "plans": [],
                          "epics": [],
                          "alongside_landings": []
                        }
                        """;

    private static final String ENDED_CLIENTS_JSON = """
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
                              "item_id": "pln-fix-loss",
                              "kind": "plan",
                              "title": "Fix the relay's event loss",
                              "outcome": "cancelled",
                              "reason": "the approach is replaced by plan relay-v2",
                              "ended_at": "2026-10-14T09:00:00Z"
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

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private String activeLocale = "en";
    private String langOverride;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        out = new StringWriter();
        err = new StringWriter();
        activeLocale = "en";
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private int run(String... args) {
        return run(null, args);
    }

    private int run(Clock clock, String... args) {
        return execute(clock, args);
    }

    /**
     * Runs a verb with the writers this test captures into. The context says the process is not
     * attached to a terminal ({@code interactiveTerminal=false}), which is what a captured writer
     * is, so the printed paths paint no role and the cases compare the plain text. The coloured
     * form is the terminal check's (`screen-captures/PLAN-240.txt`, whose attribute files show the
     * marker's yellow and the state's cyan).
     *
     * @param clock the clock, or {@code null} for the system clock
     * @param args  the verb and its arguments
     * @return the exit code
     */
    private int execute(Clock clock, String... args) {
        var env = new HashMap<>(fixture.environment());
        if (langOverride != null) {
            env.put("LANG", langOverride);
        } else if ("de".equals(activeLocale)) {
            env.put("LANG", "de_DE.UTF-8");
        } else {
            env.put("LANG", "en_US.UTF-8");
        }
        var context = new OperatorContext(
                            env,
                            fixture.base().getParent(),
                            false,
                            ClientEnvironment.capture(env),
                            null,
                            _ -> {
                            },
                            clock
        );
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    @Test
    @DisplayName("LANG=C prints every printed path and dialogue source in ASCII, with no byte above 0x7F")
    void langCPrintsAsciiOnEveryPrintedPath() throws Exception {
        try (var runningWork = startScenarioRuntime(StandardScenarios.RUNNING_WORK);
             var projectsAndStart = startScenarioRuntime(StandardScenarios.PROJECTS_AND_START);
             var reportsAndSystem = startScenarioRuntime(StandardScenarios.REPORTS_AND_SYSTEM)) {
            reportsAndSystem.goToState("system.running");
            projectsAndStart.goToState("projects.being-added");

            var printedPaths = List.of(
                                List.of("status"),
                                List.of("plans"),
                                List.of("plan", "fix-relay"),
                                List.of("projects", "--list"),
                                List.of("needs"),
                                List.of("find", "fix", "--print"),
                                List.of("runtime"),
                                List.of("reports"),
                                List.of("epic", "relay-hardening"));
            for (var path : printedPaths) {
                var rendered = executeMockLangC(runningWork, "", path.toArray(String[]::new));
                assertAsciiOutput(path.toString(), rendered);
            }
            assertAsciiOutput("[system]", executeMockLangC(reportsAndSystem, "", "system"));

            // Named sources in D2: StartRenderer, StartPrompt, StartDialogue, ConsolePrompt,
            // ReviewDialogue, WorkActionDialogue, WorkChatDialogue, StateDialogue, ConsoleNotice
            var rendererBuf = new StringWriter();
            var rendererEnv = langCEnvironment(runningWork);
            var rendererCtx = new OperatorContext(rendererEnv, runningWork.base().getParent(), true,
                                ClientEnvironment.capture(rendererEnv));
            var startPrompt = new StartPrompt(rendererCtx, new PrintWriter(rendererBuf, true), "en", true);
            var startState = StartStateResource.of(new EntryResource("E-1", EntryKind.PLAN, "pm-mcp-clients",
                                StartState.SOURCES, "A title", "a-title",
                                List.of(new SourceResource("s-1", SourceKind.DOCUMENTS, "doc/spec.adoc", null,
                                                    SourceState.STORED, SourceTrust.TRUSTED, null, null, List.of(),
                                                    null, null, List.of(), "sha256:x")),
                                List.of(new SourceKindOffer(SourceKind.DESCRIPTION, true, null, Map.of())),
                                true, true, null, null, List.of(), null), null, null, null, List.of());
            new StartRenderer(startPrompt).sources(startState, 1, 2, "pm-mcp-clients", false);
            assertAsciiOutput("StartRenderer", rendererBuf.toString());

            var promptTerm = new ByteArrayOutputStream();
            var promptBuf = new StringWriter();
            var promptCtx = new OperatorContext(rendererEnv, runningWork.base().getParent(), true,
                                ClientEnvironment.capture(rendererEnv),
                                () -> new DumbTerminal(
                                                    new ByteArrayInputStream("ok\n".getBytes(StandardCharsets.UTF_8)), promptTerm),
                                null);
            var directPrompt = new StartPrompt(promptCtx, new PrintWriter(promptBuf, true), "en", false);
            directPrompt.above("  " + Glyphs.RUNNING + " active");
            directPrompt.askInlineRaw("Ask" + StartPrompt.SUFFIX, "s", "n", null, null);
            assertAsciiOutput("StartPrompt", promptBuf.toString() + promptTerm.toString(StandardCharsets.UTF_8));

            var startDialogue = executeMockLangC(projectsAndStart, "q\n",
                                "plan", "add", "--project", "pm-mcp-clients");
            assertAll(
                                () -> assertAsciiOutput("StartDialogue", startDialogue),
                                () -> assertTrue(startDialogue.contains(" - "), startDialogue));

            var consolePromptBuf = new StringWriter();
            var consolePromptOut = AsciiOutput.of(new PrintWriter(consolePromptBuf, true), Map.of("LANG", "C"));
            consolePromptOut.print(ConsolePrompt.format("en", 1, null, false, new Style(false, false)));
            // A prompt has no line end: the writer of printed lines hands it on when it is flushed.
            consolePromptOut.flush();
            assertAsciiOutput("ConsolePrompt", consolePromptBuf.toString());

            var reviewDialogue = executeMockLangC(runningWork, "q\n", "epic", "findings", "relay-hardening");
            assertAll(
                                () -> assertAsciiOutput("ReviewDialogue", reviewDialogue),
                                () -> assertTrue(reviewDialogue.contains("findings review"), reviewDialogue));

            var runtimeStopDialogue = executeMockLangC(reportsAndSystem, "k\n", "runtime", "stop");
            assertAll(
                                () -> assertAsciiOutput("RuntimeActDialogue", runtimeStopDialogue),
                                () -> assertTrue(runtimeStopDialogue.contains("1) Stop when done <-"),
                                                    runtimeStopDialogue));

            var actionTerm = new ByteArrayOutputStream();
            var actionBuf = new StringWriter();
            var actionEnv = langCEnvironment(runningWork);
            var actionCtx = new OperatorContext(actionEnv, runningWork.base().getParent(), true,
                                ClientEnvironment.capture(actionEnv),
                                () -> new DumbTerminal(
                                                    new ByteArrayInputStream("k\n".getBytes(StandardCharsets.UTF_8)), actionTerm),
                                null);
            WorkActionDialogue.run(actionCtx, new PrintWriter(actionBuf, true),
                                "plan", "fix-relay", "pause", false, null);
            assertAsciiOutput("WorkActionDialogue", actionBuf.toString() + actionTerm.toString(StandardCharsets.UTF_8));

            var workChatDialogue = executeMockLangC(runningWork, "q\n", "plan", "chat", "fix-relay");
            assertAll(
                                () -> assertAsciiOutput("WorkChatDialogue", workChatDialogue),
                                () -> assertTrue(workChatDialogue.contains("Chat"), workChatDialogue));

            var stateDialogue = executeMockLangC(projectsAndStart, "q\n", "project", "setup", "cui-parent");
            assertAll(
                                () -> assertAsciiOutput("StateDialogue", stateDialogue),
                                () -> assertTrue(stateDialogue.contains("Record this choice? [Enter]"), stateDialogue));

            var noticeBuf = new StringWriter();
            var noticeOut = AsciiOutput.of(new PrintWriter(noticeBuf, true), Map.of("LANG", "C"));
            noticeOut.println(ConsoleNotice.formatPairedNotice("Firefox"));
            noticeOut.println(ConsoleNotice.formatHoldNotice("stalled", "fix-relay", "check"));
            assertAsciiOutput("ConsoleNotice", noticeBuf.toString());
        }
    }

    private static MockRuntime startScenarioRuntime(String scenario) throws IOException {
        var runtime = MockRuntime.start(MockRuntimeConfig.builder()
                            .webPort(0).scenario(scenario).timing(MockTiming.ORDERED).build());
        var stateDir = runtime.paths().stateDir();
        Files.createDirectories(stateDir);
        var self = ProcessHandle.current();
        Files.writeString(stateDir.resolve("runtime.json"),
                            "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                                                + self.info().startInstant().orElseThrow() + "\"}");
        Files.writeString(stateDir.resolve("control.token"), "mock-token");
        return runtime;
    }

    private static Map<String, String> langCEnvironment(MockRuntime runtime) {
        var env = new HashMap<>(runtime.environment());
        env.remove("LC_ALL");
        env.remove("LC_CTYPE");
        env.remove("LC_MESSAGES");
        env.put("LANG", "C");
        return env;
    }

    private static String executeMockLangC(MockRuntime runtime, String input, String... args) {
        var env = langCEnvironment(runtime);
        var outBuf = new StringWriter();
        var errBuf = new StringWriter();
        var termOut = new ByteArrayOutputStream();
        var inStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(env, runtime.base().getParent(), true,
                            ClientEnvironment.capture(env), () -> new DumbTerminal(inStream, termOut), null);
        PmOperator.execute(context, new PrintWriter(outBuf, true), new PrintWriter(errBuf, true), args);
        return outBuf.toString() + errBuf + termOut.toString(StandardCharsets.UTF_8);
    }

    private static void assertAsciiOutput(String surface, String text) {
        assertFalse(text.isBlank(), surface + " produced empty output");
        var highByte = text.codePoints().filter(codePoint -> codePoint > 0x7F).findFirst();
        assertTrue(highByte.isEmpty(), surface + " carries U+"
                            + (highByte.isPresent() ? Integer.toHexString(highByte.getAsInt()) : "")
                            + " under LANG=C:\n" + text);
    }

    private void writeLiveRecord() throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
    }

    private FakeRuntimeServer setupRunningServer() throws IOException {
        writeLiveRecord();
        fixture.writeToken("test-token");
        return fixture.start((request, response) -> {
            var path = request.target();
            if ("/api/v1/status".equals(path) || path.startsWith("/api/v1/status?")) {
                response.json(200, STATUS_JSON);
            } else if ("/api/v1/projects".equals(path)) {
                response.json(200, PROJECTS_JSON);
            } else if ("/api/v1/projects/pm-mcp-clients".equals(path)) {
                response.json(200, DETAIL_CLIENTS_JSON);
            } else if ("/api/v1/projects/pm-mcp-core".equals(path)) {
                response.json(200, DETAIL_CORE_JSON);
            } else if ("/api/v1/projects/plan-marshall".equals(path)) {
                response.json(200, DETAIL_PLAN_MARSHALL_JSON);
            } else if (path.startsWith("/api/v1/projects/pm-mcp-clients/ended")) {
                if (path.contains("page=2")) {
                    response.json(200, "{\"project_id\":\"pm-mcp-clients\",\"page\":2,\"total_pages\":2,\"has_newer\":true,\"has_older\":false,\"items\":[{\"id\":\"pln-page-2\",\"kind\":\"plan\",\"title\":\"Page 2 plan\",\"outcome\":\"merged\",\"ended_at\":\"2026-10-01T10:00:00Z\"}]}");
                } else {
                    response.json(200, ENDED_CLIENTS_JSON);
                }
            } else if (path.startsWith("/api/v1/projects/pm-mcp-core/ended") || path.startsWith("/api/v1/projects/plan-marshall/ended")) {
                response.json(200, "{\"project_id\":\"other\",\"page\":1,\"total_pages\":1,\"has_newer\":false,\"has_older\":false,\"items\":[]}");
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });
    }

    @Test
    @DisplayName("status renders complete hierarchical tree across projects and plans")
    void shouldRenderOverviewTree() throws Exception {
        setupRunningServer();

        int code = run("status");
        assertEquals(0, code);

        var output = out.toString();
        // Runtime header
        assertTrue(output.contains("Runtime pm-mcpd 0.9.1, running since 08:14 · 2 workers"));

        // Attention markers
        assertTrue(output.contains("!    pm-mcp-clients · needs you: 2 · 3 plans · 1 epic"), output);
        assertTrue(output.contains("pm-mcp-core · 2 plans"));
        assertTrue(output.contains("!    plan-marshall · needs you: 1 · setup needs you"), output);

        // Plans in pm-mcp-clients
        assertTrue(output.lines().anyMatch(line -> line.contains("! decision plan  ")
                            && line.contains("Console history of a") && line.contains("refine")
                            && line.contains("waiting for you")), output);
        assertTrue(output.lines().anyMatch(line -> line.contains("plan  Overview resour")
                            && line.contains("execute") && line.contains("running")), output);
        assertTrue(output.contains("in epic client work · 7 of 12 tasks"), output);
        assertTrue(output.contains("pull request #214"), output);

        // Off-track signal on Message catalogue
        assertTrue(output.contains("plan  Message catalogue"), output);
        assertTrue(output.contains("off track: repeating"));

        // Alongside landings
        assertTrue(output.contains("Alongside"));
        assertTrue(output.contains("! landing failed"));
        assertTrue(output.contains("landing CI failure \u00b7 failed"));
        assertTrue(output.contains("removing 2 moved documents from git"));
        assertTrue(output.contains("landing unknown"), output);
        assertFalse(output.contains("landing unit"), output);
    }

    @Test
    @DisplayName("status --project filters output to single project")
    void shouldFilterByProject() throws Exception {
        setupRunningServer();

        int code = run("status", "--project", "pm-mcp-core");
        assertEquals(0, code);

        var output = out.toString();
        assertTrue(output.contains("pm-mcp-core · 2 plans"));
        assertTrue(output.contains("Session log and generations"));
        assertTrue(output.contains("pull request #198"), output);

        assertFalse(output.contains("pm-mcp-clients"));
        assertFalse(output.contains("plan-marshall · setup needs you"));
    }

    @Test
    @DisplayName("status --by epic groups plans under parent epics")
    void shouldGroupByEpic() throws Exception {
        setupRunningServer();

        int code = run("status", "--project", "pm-mcp-clients", "--by", "epic");
        assertEquals(0, code);

        var output = out.toString();
        assertTrue(output.contains("epic  client work"));
        assertTrue(output.contains("1 running · 3 staged"), output);
        assertTrue(output.contains("├─"), output);
        assertTrue(output.contains("Overview resour"), output);
        assertTrue(output.contains("└─"), output);
        assertTrue(output.contains("Message catalog"), output);
        assertTrue(output.contains("without epic"), output);
        assertTrue(output.contains("Console history"), output);
    }

    @Test
    @DisplayName("status --ended renders ended work tree with outcomes, PRs, and reasons")
    void shouldRenderEndedWorkTree() throws Exception {
        setupRunningServer();

        int code = run("status", "--ended", "--project", "pm-mcp-clients");
        assertEquals(0, code);

        var output = out.toString();
        assertTrue(output.contains("pm-mcp-clients · ended work"));
        assertTrue(output.contains("plan  Relay drops events on reconnect"));
        assertTrue(output.contains("merged"));
        assertTrue(output.contains("pull request #211 https://github.com/plan-marshall/pm-mcp-clients/pull/211"));
        assertTrue(output.contains("plan  Fix the relay's event loss"));
        assertTrue(output.contains("cancelled"));
        assertTrue(output.contains("reason: the approach is replaced by plan relay-v2"));
        assertTrue(output.contains("epic  client bootstrap"));
        assertTrue(output.contains("completed"));
        assertTrue(output.contains("Page 2 plan"));
    }

    @Test
    @DisplayName("status --ended without project iterates all projects")
    void shouldRenderAllProjectsEndedWork() throws Exception {
        setupRunningServer();

        int code = run("status", "--ended");
        assertEquals(0, code);

        var output = out.toString();
        assertTrue(output.contains("pm-mcp-clients · ended work"));
        assertTrue(output.contains("Page 2 plan"));
        assertFalse(output.contains("pm-mcp-core · ended work"));
    }

    @Test
    @DisplayName("status renders the unknown word when running_since is missing")
    void shouldRenderPlaceholderWhenRunningSinceMissing() throws Exception {
        writeLiveRecord();
        fixture.writeToken("test-token");
        fixture.start((request, response) -> {
            var path = request.target();
            if ("/api/v1/status".equals(path)) {
                response.json(200, "{\"status\":\"ready\",\"version\":\"0.9.1\",\"listener\":\"unix\",\"workers_count\":2}");
            } else if ("/api/v1/projects".equals(path)) {
                response.json(200, "{\"projects\":[]}");
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });

        int code = run("status");
        assertEquals(0, code);

        var output = out.toString();
        assertTrue(output.contains("running since unknown"));
    }

    @Test
    @DisplayName("status renders the unknown word when running_since is blank")
    void shouldRenderUnknownWhenRunningSinceBlank() throws Exception {
        writeLiveRecord();
        fixture.writeToken("test-token");
        fixture.start((request, response) -> {
            var path = request.target();
            if ("/api/v1/status".equals(path)) {
                response.json(200,
                                    "{\"status\":\"ready\",\"version\":\"0.9.1\",\"listener\":\"unix\",\"workers_count\":2,"
                                                        + "\"running_since\":\"  \"}");
            } else if ("/api/v1/projects".equals(path)) {
                response.json(200, "{\"projects\":[]}");
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });

        int code = run("status");
        assertEquals(0, code);
        assertTrue(out.toString().contains("running since unknown"), out.toString());
    }

    @Test
    @DisplayName("status renders an ISO running_since as local HH:mm in the context clock's zone")
    void runningSinceUsesTheContextClockZone() throws Exception {
        writeLiveRecord();
        fixture.writeToken("test-token");
        fixture.start((request, response) -> {
            var path = request.target();
            if ("/api/v1/status".equals(path)) {
                response.json(200, "{\"status\":\"ready\",\"version\":\"0.9.1\",\"listener\":\"unix\",\"running_since\":\"2026-10-20T10:14:00Z\",\"workers_count\":2}");
            } else if ("/api/v1/projects".equals(path)) {
                response.json(200, "{\"projects\":[]}");
            } else {
                response.send(404, null, "{\"error\":\"not_found\"}");
            }
        });
        var clock = Clock.fixed(Instant.parse("2026-10-20T12:00:00Z"), ZoneId.of("Pacific/Auckland"));

        int code = run(clock, "status");
        assertEquals(0, code);

        var output = out.toString();
        assertTrue(output.contains("running since 23:14"), output);
    }

    @Test
    @DisplayName("plans command delegates to overview tree")
    void shouldExecutePlansCommand() throws Exception {
        setupRunningServer();

        int code = run("plans");
        assertEquals(0, code);

        var output = out.toString();
        assertTrue(output.contains("Runtime pm-mcpd 0.9.1"));
        assertTrue(output.contains("pm-mcp-clients"));
    }

    @Test
    @DisplayName("status renders German bundle texts when LANG=de")
    void shouldRenderGermanMessages() throws Exception {
        activeLocale = "de";
        setupRunningServer();

        int code = run("status");
        assertEquals(0, code);

        var output = out.toString();
        assertTrue(output.contains("3 Pläne · 1 Epic"));
        assertTrue(output.contains("belegt"));
    }

    @Test
    @DisplayName("status --json outputs JSON payload for status and project detail")
    void shouldRenderJsonStatusAndDetail() throws Exception {
        setupRunningServer();

        // 1. status --json
        int codeStatus = run("status", "--json");
        assertEquals(0, codeStatus);
        var jsonStatus = out.toString();
        assertTrue(jsonStatus.contains("\"status\""));
        assertTrue(jsonStatus.contains("\"ready\""));

        // 2. status --json --project pm-mcp-clients
        out.getBuffer().setLength(0);
        int codeDetail = run("status", "--json", "--project", "pm-mcp-clients");
        assertEquals(0, codeDetail);
        var jsonDetail = out.toString();
        assertTrue(jsonDetail.contains("\"project_id\""));
        assertTrue(jsonDetail.contains("\"pm-mcp-clients\""));
    }

    @Test
    @DisplayName("OutputSafety strips ANSI CSI, OSC sequences and control characters")
    void outputSafety() {
        assertEquals("", OutputSafety.stripControlSequences(null));
        assertEquals("", OutputSafety.stripControlSequences(""));
        assertEquals("Clean Text", OutputSafety.stripControlSequences("Clean Text"));
        assertEquals("Red Alert", OutputSafety.stripControlSequences("\u001B[31mRed Alert\u001B[0m"));
        assertEquals("Title Content", OutputSafety.stripControlSequences("\u001B]0;Window Title\u0007Title Content"));
        assertEquals("No\nLineBreaks", OutputSafety.stripControlSequences("No\nLine\rBreaks"));
    }
}

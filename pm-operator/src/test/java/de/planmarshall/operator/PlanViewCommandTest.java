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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.planview.ActivityKindsFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("PlanViewCommandTest")
@EnableGeneratorController
class PlanViewCommandTest {

    /** The zone the expected times of the activity are written in. */
    private static final Clock UTC = Clock.fixed(Instant.parse("2026-12-23T15:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    /** The task whose activity the runtime serves beside the process. */
    private String activityOf = "none";
    private String planId = "fix-relay";
    private String phaseState = "running";
    private String epicId = "relay-hardening";
    private String roleOfTheRunningTask = "implement";
    /** The pages of what needs the operator, none where the runtime does not serve the list. */
    private List<String> needs = List.of();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private int execute(String... args) {
        var env = new HashMap<>(fixture.environment());
        env.put("TERM", "dumb");
        var context = new OperatorContext(env, tempDir, true);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    @Test
    @DisplayName("prints the head, the route with the word of each sign, and the commands that lead on (DR-32)")
    void shouldRenderIndentedProcessTree() throws Exception {
        serveFixRelay();

        int code = execute("plan", "fix-relay");
        var output = out.toString();

        assertEquals(0, code);
        assertEquals("""
                            Fix Relay Transport
                              ▶ A model works  6 min
                                TASK-003 implement
                                execute 1/2 · 2 h 10 min in all
                                #214 https://github.com/plan-marshall/pm-mcp-clients/pull/214
                                in pm-mcp-clients · epic relay-hardening

                              ✓ done     init                                                          2 min
                              ▶ running  execute  1 of 2 tasks                                        25 min
                                ✓ done     TASK-001 implement                                         10 min
                                ▶ running  TASK-003 implement                                          6 min
                              ○ to come  finalize

                              plan fix-relay --all             every step of the process
                              plan fix-relay --tokens          tokens so far 412 k
                              status --project pm-mcp-clients  its project
                              epic relay-hardening             its epic
                            """, output);
    }

    @Test
    @DisplayName("German prints the commands as they must be typed, and translates what they lead to (CR2-088)")
    void germanKeepsTheCommands() throws Exception {
        serveFixRelay();

        int code = execute(Clock.systemUTC(), "de", "plan", "fix-relay", "--print");
        var lines = out.toString().lines().map(line -> line.strip().replaceAll(" {2,}", "  ")).toList();

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(lines.containsAll(List.of(
                                                "plan fix-relay --all  alle Schritte des Prozesses",
                                                "plan fix-relay --tokens  Tokens bisher 412 Tsd.",
                                                "status --project pm-mcp-clients  sein Projekt",
                                                "epic relay-hardening  sein Epic")), out.toString()));
    }

    @Test
    @DisplayName("--tokens prints the tokens by phase and by role below the route (CR2-001)")
    void tokensByPhaseAndRole() throws Exception {
        serveFixRelay();

        int code = execute("plan", "fix-relay", "--tokens");
        var lines = out.toString().lines().map(line -> line.strip().replaceAll(" {2,}", "  ")).toList();

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(lines.containsAll(List.of("by phase", "execute  60 k", "by role", "implement  60 k")),
                                                out.toString()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"TASK-001", "TASK-003"})
    @DisplayName("--activity has the path the view has: the phase of the task by its name (CR2-110)")
    void activityHasTheOnePath(String task) throws Exception {
        activityOf = task;
        serveFixRelay();

        int code = execute("plan", "fix-relay", "--activity", task);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals("pm-mcp-clients \u203a relay-hardening \u203a Fix Relay Transport \u203a execute \u203a " + task,
                                                TestText.plain(out.toString()).lines().findFirst().orElse("")));
    }

    @Test
    @DisplayName("where no width is known a line of the route stays whole, with a gap before its time")
    void longLineStaysWhole() throws Exception {
        roleOfTheRunningTask = String.join(" ", Stream.generate(Generators.letterStrings(8, 9)::next).limit(12).toList());
        serveFixRelay();

        int code = execute("plan", "fix-relay");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().lines().anyMatch(line -> line.endsWith("TASK-003 " + roleOfTheRunningTask + "  6 min")),
                                                out.toString()));
    }

    @ParameterizedTest
    @CsvSource({"cancel, next", "-x, -y"})
    @DisplayName("the commands for a plan and an epic named like a subcommand or an option open them, and run nothing else")
    void idsLikeASubcommandOrAnOption(String plan, String epic) throws Exception {
        planId = plan;
        epicId = epic;
        serveFixRelay();
        assertEquals(0, execute("plan", "--print", "--", planId), err.toString());
        var commands = out.toString().lines().map(line -> line.strip().split(" {2,}")[0]).toList();
        out.getBuffer().setLength(0);

        int code = execute("plan", "--all", "--", planId);

        assertAll(
                            () -> assertTrue(commands.containsAll(List.of("plan --all -- " + plan, "plan --tokens -- " + plan,
                                                "epic -- " + epic)), commands.toString()),
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().startsWith("Fix Relay Transport"), out.toString()));
    }

    @ParameterizedTest(name = "the later page can be read: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("a question whose id a later page has too, or may have, is answered by its address")
    void sharedIdOnALaterPage(boolean readable) throws Exception {
        var question = Generators.letterStrings(8, 16).next();
        var own = new NeedsOperatorPage(1, 2, false, true, 2, List.of(need(planId, "Q-014", question))).toJson();
        var later = new NeedsOperatorPage(2, 2, true, false, 2, List.of(need("other-plan", "Q-014", Generators.letterStrings(8, 16).next())));
        needs = readable ? List.of(own, later.toJson()) : List.of(own);
        phaseState = "waiting_for_you";
        serveFixRelay();

        int code = execute("plan", "fix-relay");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("Q-014 " + question), out.toString()),
                            () -> assertTrue(out.toString().contains("answer fix-relay/Q-014"), out.toString()));
    }

    @ParameterizedTest(name = "a need was answered meanwhile: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("a needs list that changed between two pages does not make a question's id unique")
    void listThatChangedWhileItWasRead(boolean answered) throws Exception {
        var own = need(planId, "Q-014", Generators.letterStrings(8, 16).next());
        needs = List.of(new NeedsOperatorPage(1, 2, false, true, 2, List.of(own)).toJson(),
                            new NeedsOperatorPage(2, 2, true, false, answered ? 1 : 3, answered ? List.of() : List.of(own, own)).toJson());
        phaseState = "waiting_for_you";
        serveFixRelay();

        int code = execute("plan", "fix-relay");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("answer fix-relay/Q-014"), out.toString()));
    }

    @Test
    @DisplayName("a further page of the needs that cannot be read leaves the need out, and the plan is printed")
    void unreadableLaterPage() throws Exception {
        needs = List.of(new NeedsOperatorPage(1, 2, false, true, 2, List.of(need("other-plan", "Q-001", "other"))).toJson());
        serveFixRelay();

        int code = execute("plan", "fix-relay");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().startsWith("Fix Relay Transport"), out.toString()),
                            () -> assertFalse(out.toString().contains("Q-001"), out.toString()));
    }

    @Test
    @DisplayName("what needs the operator in the plan is found on a later page too")
    void needOnALaterPage() throws Exception {
        var question = Generators.letterStrings(8, 16).next();
        needs = List.of(new NeedsOperatorPage(1, 2, false, true, 2, List.of(need("other-plan", "Q-001", "other"))).toJson(),
                            new NeedsOperatorPage(2, 2, true, false, 2, List.of(need(planId, "Q-014", question))).toJson());
        phaseState = "waiting_for_you";
        serveFixRelay();

        int code = execute("plan", "fix-relay");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("Q-014 " + question), out.toString()),
                            () -> assertTrue(out.toString().contains("answer Q-014"), out.toString()));
    }

    private static NeedsOperatorItem need(String plan, String id, String title) {
        return new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/plans/" + plan + "/decisions/" + id, null, null,
                            new WorkLocation(plan, plan, null), UTC.instant(), "plan", title, null);
    }

    private void serveFixRelay() throws IOException {
        fixture.start((request, response) -> {
            if (("/api/v1/plans/fix-relay/tasks/" + activityOf + "/activity").equals(request.target())) {
                response.json(200, ActivityKindsFixture.activity("", ActivityKindsFixture.entry(1, "14:02:11", "harness", "text",
                                    "\"text\":\"Reading.\"")).replace("TASK-003", activityOf));
                return;
            }
            var page = request.target().endsWith("?page=2") ? 1 : 0;
            if (request.target().startsWith("/api/v1/machine/needs-operator") && page < needs.size()) {
                response.json(200, needs.get(page));
                return;
            }
            if (("/api/v1/plans/" + planId + "/process").equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "plan_id": "fix-relay",
                                      "title": "Fix Relay Transport",
                                      "project": {
                                        "project_id": "pm-mcp-clients",
                                        "display_name": "pm-mcp-clients"
                                      },
                                      "epic": {
                                        "epic_id": "relay-hardening",
                                        "title": "relay-hardening"
                                      },
                                      "current_phase": "execute",
                                      "phase_state": "running",
                                      "duration_seconds": 7800,
                                      "pull_request_number": 214,
                                      "pull_request_url": "https://github.com/plan-marshall/pm-mcp-clients/pull/214",
                                      "tokens_so_far": {
                                        "total": 412000,
                                        "input": 380000,
                                        "output": 32000,
                                        "floor": false,
                                        "tasks_total": 7,
                                        "tasks_measured": 7,
                                        "none_yet": false,
                                        "not_measured": false
                                      },
                                      "nodes": [
                                        {
                                          "node_id": "init",
                                          "title": "phase init",
                                          "kind": "phase",
                                          "state": "done",
                                          "duration_seconds": 120,
                                          "sub_nodes": [],
                                          "leaf_tasks": []
                                        },
                                        {
                                          "node_id": "execute",
                                          "title": "phase execute",
                                          "kind": "phase",
                                          "state": "running",
                                          "duration_seconds": 1500,
                                          "sub_nodes": [
                                            {
                                              "node_id": "envelope-ready",
                                              "title": "envelope-ready",
                                              "kind": "state",
                                              "state": "running",
                                              "run_count": 3,
                                              "current_run": 3,
                                              "duration_seconds": 360,
                                              "sub_nodes": [],
                                              "leaf_tasks": [
                                                {
                                                  "task_id": "TASK-001",
                                                  "role": "implement",
                                                  "harness": "claude",
                                                  "model": "sonnet",
                                                  "attempt": 1,
                                                  "status": "done",
                                                  "duration_seconds": 600,
                                                  "tokens_so_far": 12000
                                                },
                                                {
                                                  "task_id": "TASK-003",
                                                  "role": "implement",
                                                  "harness": "claude",
                                                  "model": "sonnet",
                                                  "attempt": 1,
                                                  "status": "running",
                                                  "duration_seconds": 360,
                                                  "tokens_so_far": 48000
                                                }
                                              ]
                                            }
                                          ],
                                          "leaf_tasks": []
                                        },
                                        {
                                          "node_id": "finalize",
                                          "title": "phase finalize",
                                          "kind": "phase",
                                          "state": "planned",
                                          "duration_seconds": 0,
                                          "sub_nodes": [],
                                          "leaf_tasks": []
                                        }
                                      ],
                                      "current_position_path": ["execute", "envelope-ready", "TASK-003"]
                                    }
                                    """.replace("\"plan_id\": \"fix-relay\"", "\"plan_id\": \"" + planId + "\"")
                                    .replace("\"epic_id\": \"relay-hardening\"", "\"epic_id\": \"" + epicId + "\"")
                                    .replace("\"phase_state\": \"running\"", "\"phase_state\": \"" + phaseState + "\"")
                                    .replaceFirst("(\"TASK-003\",\\s+\"role\": \")implement", "$1" + roleOfTheRunningTask));
            } else {
                response.send(404, null, "");
            }
        });
    }

    @Test
    @DisplayName("formats durations correctly for sub-minute, minute, multi-hour, and multi-day intervals")
    void shouldFormatPlanDurationsCorrectly() {
        assertAll(
                            () -> assertEquals("0 s", Display.duration("en", 0)),
                            () -> assertEquals("45 s", Display.duration("en", 45)),
                            () -> assertEquals("2 min", Display.duration("en", 120)),
                            () -> assertEquals("1 h 1 min", Display.duration("en", 3660)),
                            () -> assertEquals("2 d", Display.duration("en", 172_800)),
                            () -> assertEquals("2 T", Display.duration("de", 172_800))
        );
    }

    @Test
    @DisplayName("renders pruned phases with · not in this plan")
    void shouldRenderPrunedPhases() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/plans/docs-typo/process".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "plan_id": "docs-typo",
                                      "title": "Fix Documentation Typo",
                                      "project": {
                                        "project_id": "pm-mcp-clients"
                                      },
                                      "current_phase": "execute",
                                      "phase_state": "running",
                                      "duration_seconds": 180,
                                      "tokens_so_far": {
                                        "total": 12000,
                                        "input": 11000,
                                        "output": 1000,
                                        "floor": false,
                                        "tasks_total": 2,
                                        "tasks_measured": 2,
                                        "none_yet": false,
                                        "not_measured": false
                                      },
                                      "nodes": [
                                        {
                                          "node_id": "init",
                                          "title": "phase init",
                                          "kind": "phase",
                                          "state": "done",
                                          "duration_seconds": 60,
                                          "sub_nodes": [],
                                          "leaf_tasks": []
                                        },
                                        {
                                          "node_id": "refine",
                                          "title": "refine, outline, plan",
                                          "kind": "phase",
                                          "state": "not_in_plan",
                                          "prune_reason": "other_lane",
                                          "duration_seconds": 0,
                                          "sub_nodes": [],
                                          "leaf_tasks": []
                                        }
                                      ],
                                      "current_position_path": ["init"]
                                    }
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("plan", "docs-typo", "--all");
        var output = out.toString();

        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("· outside  not in this plan  1\n"), output),
                            () -> assertTrue(output.contains("· outside  the planning lane this plan did not take  1\n      · outside  refine, outline, plan\n"), output)
        );
    }

    @Test
    @DisplayName("renders worker task activity with model text, tools, and off-track warning")
    void shouldRenderWorkerTaskActivity() throws Exception {
        serveActivity("TASK-003", ActivityKindsFixture.activity(
                            "\"off_track\":{\"signal\":\"repeating\",\"action\":\"shown\",\"value\":5,\"threshold\":5}",
                            ActivityKindsFixture.entry(1, "14:02:11", "harness", "text",
                                                "\"text\":\"Reading the relay's transport before changing it.\""),
                            ActivityKindsFixture.entry(2, "14:02:14", "harness", "tool_call",
                                                "\"tool\":{\"name\":\"read\",\"target\":\"pm-relay/src/main/java/Transport.java\"}"),
                            ActivityKindsFixture.entry(3, "14:02:15", "harness", "tool_result",
                                                "\"result\":{\"bytes\":2048,\"failed\":false}"),
                            ActivityKindsFixture.entry(4, "14:02:20", "harness", "tool_call",
                                                "\"tool\":{\"name\":\"bash\",\"target\":\"./mvnw test\"}"),
                            ActivityKindsFixture.entry(5, "14:02:58", "harness", "tool_result",
                                                "\"result\":{\"bytes\":4096,\"failed\":true}"),
                            ActivityKindsFixture.entry(6, "14:03:02", "runtime", "file_changed",
                                                "\"path\":\"pm-relay/src/main/java/Transport.java\"")));

        int code = execute(UTC, "en", "plan", "fix-relay", "--task", "TASK-003");
        var output = out.toString();

        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("fix-relay › TASK-003")),
                            () -> assertTrue(output.contains("implement · claude sonnet · attempt 1")),
                            () -> assertTrue(output.contains("  14:02:11  wrote     Reading the relay's transport"), output),
                            () -> assertTrue(output.contains(
                                                "  14:02:14  tool      read pm-relay/src/main/java/Transport.java  2 KB"), output),
                            () -> assertTrue(output.contains("  14:02:20  tool      bash ./mvnw test  failed · 4 KB"), output),
                            () -> assertTrue(output.contains("  14:03:02  changed   pm-relay/src/main/java/Transport.java"),
                                                output),
                            () -> assertTrue(TestText.plain(output).contains("⚠ off track  repeating (5 of 5): shown"), output)
        );
    }

    @Test
    @DisplayName("paints the warning sign of an off-track worker in the attention role, the text stays plain")
    void shouldPaintTheWarningSignOfAnOffTrackWorker() throws Exception {
        serveActivity("TASK-003", ActivityKindsFixture.activity(
                            "\"off_track\":{\"signal\":\"repeating\",\"action\":\"shown\",\"value\":5,\"threshold\":5}",
                            ActivityKindsFixture.entry(1, "14:02:11", "harness", "text", "\"text\":\"Reading.\"")));
        var env = new HashMap<>(fixture.environment());
        env.put("TERM", "xterm-256color");
        var context = new OperatorContext(env, tempDir, true, new ClientEnvironment("en", false, List.of(), Map.of()),
                            null, null, UTC);

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                            "plan", "fix-relay", "--task", "TASK-003");
        var output = out.toString();

        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains(
                                                "  \u001b[33m\u26a0\u001b[0m off track  repeating (5 of 5): shown"), output)
        );
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"en", "de"})
    @DisplayName("prints one entry of each kind as the lines the full-screen level draws")
    void shouldPrintTheLinesOfTheLevel(String locale) throws Exception {
        serveActivity("TASK-003", ActivityKindsFixture.ALL_KINDS);
        var expected = "de".equals(locale) ? ActivityKindsFixture.GERMAN : ActivityKindsFixture.ENGLISH;

        int code = execute(UTC, locale, "plan", "fix-relay", "--activity", "TASK-003");
        var entryLines = out.toString().lines().filter(line -> line.startsWith("  14:")).toList();

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(expected, entryLines));
    }

    @Test
    @DisplayName("removes a control sequence from a text, a tool target, a path and a destination")
    void shouldSanitizeTerminalControlSequences() throws Exception {
        var esc = "\\u001B[31m";
        var osc = "\\u001B]0;title\\u0007";
        serveActivity("TASK-INJECT", ActivityKindsFixture.activity("",
                            ActivityKindsFixture.entry(1, "14:00:00", "harness", "text",
                                                "\"text\":\"Malicious " + esc + "Injected\\u001B[0m" + osc + " text\""),
                            ActivityKindsFixture.entry(2, "14:00:01", "harness", "tool_call",
                                                "\"tool\":{\"name\":\"bash\",\"target\":\"" + esc + "rm" + osc + " -rf\"}"),
                            ActivityKindsFixture.entry(3, "14:00:02", "runtime", "file_changed",
                                                "\"path\":\"" + esc + "a/" + osc + "b.java\""),
                            ActivityKindsFixture.entry(4, "14:00:03", "server", "egress",
                                                "\"egress\":{\"destination\":\"" + esc + "evil.example" + osc + ":443\"}")));

        int code = execute(UTC, "en", "plan", "fix-relay", "--task", "TASK-INJECT");
        var output = out.toString();

        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertFalse(output.contains("\u001B"), "no control sequence reaches the terminal"),
                            () -> assertFalse(output.contains("\u0007"), "no control character reaches the terminal"),
                            () -> assertTrue(output.contains("  14:00:00  wrote     Malicious Injected text"), output),
                            () -> assertTrue(output.contains("  14:00:01  tool      bash rm -rf"), output),
                            () -> assertTrue(output.contains("  14:00:02  changed   a/b.java"), output),
                            () -> assertTrue(output.contains("  14:00:03  refused   connection to evil.example:443"), output));
    }

    @Test
    @DisplayName("renders epic process view with running and staged plans and review status")
    void shouldRenderEpicProcess() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/epics/relay-hardening/process".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "epic_id": "relay-hardening",
                                      "project": "pm-mcp-clients",
                                      "title": "Relay Hardening",
                                      "state": "running",
                                      "running_plans": [
                                        {
                                          "plan_id": "fix-relay",
                                          "title": "Fix Relay Transport",
                                          "current_phase": "execute",
                                          "phase_state": "running",
                                          "tasks_done": 4,
                                          "tasks_total": 7,
                                          "running": true
                                        }
                                      ],
                                      "staged_plans": [
                                        {
                                          "plan_id": "relay-auth-v2",
                                          "title": "Relay Auth v2",
                                          "current_phase": "init",
                                          "phase_state": "staged",
                                          "tasks_done": 0,
                                          "tasks_total": 4,
                                          "running": false
                                        }
                                      ],
                                      "alongside_landings": ["remediation.ci-failure · done"],
                                      "review_ready": false
                                    }
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("epic", "relay-hardening");
        var output = out.toString();

        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("pm-mcp-clients › Relay Hardening")),
                            () -> assertTrue(output.contains("relay-hardening · epic · running · 1 running · 1 staged")),
                            () -> assertTrue(output.contains("running plans:")),
                            () -> assertTrue(output.contains("▶ running   Fix Relay Transport")),
                            () -> assertTrue(output.contains("staged plans:")),
                            () -> assertTrue(output.contains("○ staged    Relay Auth v2")),
                            () -> assertTrue(output.contains("completion review: completion review in progress")),
                            () -> assertTrue(output.contains("CI failure · done"))
        );
    }

    @Test
    @DisplayName("renders process tree with leafJob, depth options, and tokens variations")
    void shouldRenderLeafJobAndDepthOptions() throws Exception {
        fixture.start((request, response) -> {
            if (request.target().startsWith("/api/v1/plans/build-plan/process") && "GET".equals(request.method())) {
                response.json(200, """
                                    {
                                      "plan_id": "build-plan",
                                      "title": "Build Plan",
                                      "project": {
                                        "project_id": "pm-mcp-clients"
                                      },
                                      "current_phase": "execute",
                                      "phase_state": "running",
                                      "duration_seconds": 90,
                                      "nodes": [
                                        {
                                          "node_id": "phase-build",
                                          "title": "Build Phase",
                                          "kind": "phase",
                                          "state": "running",
                                          "duration_seconds": 90,
                                          "sub_nodes": [],
                                          "leaf_tasks": [],
                                          "leaf_job": {
                                            "kind": "compile",
                                            "status": "running",
                                            "outcome": "success",
                                            "duration_seconds": 45,
                                            "waits_slot": true
                                          }
                                        }
                                      ]
                                    }
                                    """);
            } else if ("/api/v1/plans/non-existent/process".equals(request.target())) {
                response.send(404, null, "{\"error\": \"not_found\"}");
            } else if ("/api/v1/plans".equals(request.target())) {
                response.json(200, """
                                    {"plans":[{"id":"build-plan","phase":"execute","state":"running"}]}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        int code1 = execute("plan", "build-plan", "--depth", "1");
        var output1 = out.toString();
        assertEquals(0, code1);
        assertTrue(output1.contains("Build Phase"));

        out.getBuffer().setLength(0);
        int code2 = execute("plan", "build-plan", "--all");
        var output2 = out.toString();
        assertEquals(0, code2);
        assertTrue(output2.contains("job (compile)"), output2);
        assertTrue(output2.contains("waits for a build slot"), output2);

        out.getBuffer().setLength(0);
        int code3 = execute("plan", "non-existent");
        assertEquals(1, code3);
        assertTrue(err.toString().contains("\u2717"), err.toString());
        assertFalse(out.toString().contains("\u2717"), out.toString());

        out.getBuffer().setLength(0);
        int code4 = execute("plan");
        var output4 = out.toString();
        assertEquals(0, code4);
        assertTrue(output4.contains("Running Plans:"));
        assertTrue(output4.contains("build-plan"));
    }

    @Test
    @DisplayName("prints generated values of an entry as they came")
    void shouldPrintGeneratedValues() throws Exception {
        var text = Generators.letterStrings(8, 24).next();
        var path = Generators.letterStrings(4, 12).next() + "/" + Generators.letterStrings(4, 12).next() + ".java";
        var questionId = "Q-" + Generators.integers(100, 999999).next();
        serveActivity("TASK-003", ActivityKindsFixture.activity("",
                            ActivityKindsFixture.entry(1, "12:00:01", "harness", "text", "\"text\":\"" + text + "\""),
                            ActivityKindsFixture.entry(2, "12:00:05", "runtime", "file_changed", "\"path\":\"" + path + "\""),
                            ActivityKindsFixture.entry(3, "12:00:10", "server", "question",
                                                "\"question_id\":\"" + questionId + "\"")));

        int code = execute(UTC, "en", "plan", "fix-relay", "--task", "TASK-003");
        var output = out.toString();

        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("fix-relay › TASK-003"), output),
                            () -> assertTrue(output.contains("  12:00:01  wrote     " + text), output),
                            () -> assertTrue(output.contains("  12:00:05  changed   " + path), output),
                            () -> assertTrue(output.contains("  12:00:10  asked     " + questionId), output));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
                        en | %d older entries gave way | This harness reports no steps; only what the server saw is shown. | No activity entries yet.
                        de | %d ältere Einträge sind entfallen | Dieses Harness meldet keine Schritte; gezeigt wird nur, was der Server gesehen hat. | Noch keine Aktivitätseinträge.
                        """)
    @DisplayName("prints the notes the full-screen level draws: the gap, the harness without steps, no entries")
    void shouldPrintTheNotesOfTheLevel(String locale, String gap, String serverOnly, String empty) throws Exception {
        var count = Generators.integers(2, 99).next();
        // No count is served: the first position the journal still holds shows how many gave way.
        serveActivity("TASK-003", ActivityKindsFixture.activity("\"server_only\":true",
                            ActivityKindsFixture.entry(count + 1, "14:03:05", "harness", "turn",
                                                "\"stop_reason\":\"end_turn\"")));

        int code = execute(UTC, locale, "plan", "fix-relay", "--activity", "TASK-003");
        var lines = out.toString().lines().toList();

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(List.of("  " + gap.formatted(count), "  " + serverOnly, "  " + empty),
                                                lines.subList(2, lines.size()), out.toString()));
    }

    @Test
    @DisplayName("prints no note for a whole journal of a harness that reports its steps")
    void shouldPrintNoNoteForAWholeJournal() throws Exception {
        var text = Generators.letterStrings(8, 24).next();
        serveActivity("TASK-003", ActivityKindsFixture.activity("\"server_only\":false",
                            ActivityKindsFixture.entry(1, "12:00:01", "harness", "text", "\"text\":\"" + text + "\"")));

        int code = execute(UTC, "en", "plan", "fix-relay", "--activity", "TASK-003");
        var lines = out.toString().lines().toList();

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(List.of("  12:00:01  wrote     " + text), lines.subList(2, lines.size()),
                                                out.toString()));
    }

    @Test
    @DisplayName("reads the activity page by page: the first without a position, each further one at the last position")
    void shouldReadTheFurtherPages() throws Exception {
        var first = Generators.letterStrings(8, 24).next();
        var second = Generators.letterStrings(8, 24).next();
        var third = Generators.letterStrings(8, 24).next();
        var target = "/api/v1/plans/fix-relay/tasks/TASK-003/activity";
        var pages = Map.of(
                            target, ActivityKindsFixture.activity("\"next_cursor\":1,\"has_more\":true",
                                                ActivityKindsFixture.entry(1, "12:00:01", "harness", "text",
                                                                    "\"text\":\"" + first + "\"")),
                            target + "?cursor=1", ActivityKindsFixture.activity("\"next_cursor\":2,\"has_more\":true",
                                                ActivityKindsFixture.entry(2, "12:00:02", "harness", "text",
                                                                    "\"text\":\"" + second + "\"")),
                            target + "?cursor=2", ActivityKindsFixture.activity("\"next_cursor\":3,\"has_more\":false",
                                                ActivityKindsFixture.entry(3, "12:00:03", "harness", "text",
                                                                    "\"text\":\"" + third + "\"")));
        var asked = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            var body = pages.get(request.target());
            if (body != null && "GET".equals(request.method())) {
                asked.add(request.target());
                response.json(200, body);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute(UTC, "en", "plan", "fix-relay", "--activity", "TASK-003");
        var lines = out.toString().lines().toList();

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(List.of(target, target + "?cursor=1", target + "?cursor=2"), List.copyOf(asked)),
                            () -> assertEquals(List.of("  12:00:01  wrote     " + first, "  12:00:02  wrote     " + second,
                                                "  12:00:03  wrote     " + third), lines.subList(2, lines.size()), out.toString()));
    }

    @Test
    @DisplayName("fails when a further page fails, and prints no first page as if it were the whole activity")
    void shouldFailWhenAFurtherPageFails() throws Exception {
        var text = Generators.letterStrings(8, 24).next();
        var target = "/api/v1/plans/fix-relay/tasks/TASK-003/activity";
        var firstPage = ActivityKindsFixture.activity("\"next_cursor\":1,\"has_more\":true",
                            ActivityKindsFixture.entry(1, "12:00:01", "harness", "text", "\"text\":\"" + text + "\""));
        var asked = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            asked.add(request.target());
            if (target.equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, firstPage);
            } else {
                response.send(500, null, "");
            }
        });

        int code = execute(UTC, "en", "plan", "fix-relay", "--activity", "TASK-003");

        assertAll(
                            () -> assertNotEquals(0, code, out.toString()),
                            () -> assertEquals(List.of(target, target + "?cursor=1"), List.copyOf(asked)),
                            () -> assertFalse(out.toString().contains(text), out.toString()),
                            () -> assertFalse(err.toString().isBlank(), "the failure is said"));
    }

    private void serveActivity(String taskId, String body) throws IOException {
        var target = "/api/v1/plans/fix-relay/tasks/" + taskId + "/activity";
        fixture.start((request, response) -> {
            if (target.equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, body);
            } else {
                response.send(404, null, "");
            }
        });
    }

    private int execute(Clock clock, String locale, String... args) {
        var env = new HashMap<>(fixture.environment());
        env.put("TERM", "dumb");
        var context = new OperatorContext(env, tempDir, true, new ClientEnvironment(locale, false, List.of(), Map.of()),
                            null, null, clock);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }
}

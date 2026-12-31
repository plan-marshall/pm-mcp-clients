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

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.operator.tui.Glyphs;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("PlanCommand")
@EnableGeneratorController
class PlanCommandTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

    private static final String COMPLETION_REPORT = """
                        {
                          "plan": "fix-relay",
                          "outcome": "merged",
                          "outcome_description": "merged: the pull request #214 was merged into main",
                          "pull_request": "214",
                          "pull_request_url": "https://github.com/plan-marshall/pm-mcp-clients/pull/214",
                          "ended": "today 11:20",
                          "from": "pm-mcp-clients > relay-hardening > fix-relay",
                          "reason": "—",
                          "ran": "2 h 40 min, 08:40 to 11:20 · paused 20 min by you",
                          "run_duration_seconds": 9600,
                          "deliverables": [
                            {"title": "cursor write order", "state": "done"},
                            {"title": "a test per transport, websocket and SSE", "state": "done"},
                            {"title": "fsync of the cursor file", "state": "done"}
                          ],
                          "replanning": [
                            {"trigger": "the base moved", "time": "09:55", "change": "TASK-5 added"}
                          ],
                          "decisions": [
                            {"id": "Q-003", "text": "Rebase onto main", "by": "you, the web app"},
                            {"id": "Q-005", "text": "", "by": "the plan"}
                          ],
                          "own_calls": [
                            {"kind": "shortcut", "description": "reuse the SSE adapter",
                             "limit": "single subscriber", "ends_when": "a second subscriber connects",
                             "judgment": "conflicts", "conflict_target": "the transport test"},
                            {"kind": "design", "description": "the relay writes the cursor",
                             "judgment": "consistent"}
                          ],
                          "change_map": {"diagram": "relay -> cursor\\n  +--> sse",
                                         "state": "partial", "cause": "the vendored tree is not tracked"},
                          "tokens": {
                            "total": 412000,
                            "input": 380000,
                            "output": 32000,
                            "floor": true,
                            "coverage": {
                              "total_tasks": 41,
                              "unmeasured": 3,
                              "reason": "their worker was terminated",
                              "workers": 6,
                              "models": 3
                            },
                            "by_phase": [
                              {
                                "name": "refine",
                                "total": 38000,
                                "input": 35000,
                                "output": 3000,
                                "floor": false,
                                "unmeasured": 0,
                                "components": {
                                  "input": 25000,
                                  "cache_read": 10000,
                                  "cache_write": 0,
                                  "output": 2500,
                                  "reasoning": 500
                                }
                              }
                            ],
                            "by_role": [
                              {
                                "name": "planner",
                                "harness_model": "claude:opus-5.5",
                                "effort": "high",
                                "total": 128000,
                                "input": 120000,
                                "output": 8000,
                                "floor": false,
                                "unmeasured": 0,
                                "components": {
                                  "input": 100000,
                                  "cache_read": 20000,
                                  "cache_write": 0,
                                  "output": 7000,
                                  "reasoning": 1000
                                }
                              }
                            ],
                            "by_model": [
                              {
                                "name": "claude:opus-5.5",
                                "total": 128000,
                                "input": 120000,
                                "output": 8000,
                                "floor": false,
                                "unmeasured": 0
                              }
                            ],
                            "waste": {
                              "total": 52000,
                              "share_percent": 13,
                              "no_product_tokens": 18000,
                              "no_product_tasks": 2,
                              "retries_tokens": 21000,
                              "retries_causes": ["retryable 1", "stall 1"],
                              "remediation_tokens": 13000,
                              "remediation_causes": ["returned with findings 1"]
                            }
                          }
                        }
                        """;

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
        return execute(new PrintWriter(out), args);
    }

    private int execute(PrintWriter console, String... args) {
        var context = new OperatorContext(fixture.environment(), tempDir, true);
        return PmOperator.execute(context, console, new PrintWriter(err), args);
    }

    private int executeWithLocale(String locale, String... args) {
        var clientEnv = new ClientEnvironment(locale, false, List.of(), Map.of());
        var context = new OperatorContext(fixture.environment(), tempDir, true, clientEnv, null, null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private static String plain(String line) {
        return line.replaceAll("\u001b\\[[0-9;]*m", "");
    }

    @Nested
    @DisplayName("the printed plan and its report say words, not wire values (PLAN-UI3-15)")
    class PrintedWords {

        private final String planId = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();

        private String tree() {
            return """
                                {"plan_id":"%s","current_phase":"execute","phase_state":"waiting_for_operator",
                                 "nodes":[
                                   {"node_id":"n1","title":"alpha","kind":"state","state":"done","sub_nodes":[],"leaf_tasks":[]},
                                   {"node_id":"n2","title":"beta","kind":"state","state":"waiting_for_operator","sub_nodes":[],
                                    "leaf_tasks":[{"task_id":"TASK-1","role":"tester","status":"running"}]},
                                   {"node_id":"n3","title":"gamma","kind":"state","state":"not_taken","sub_nodes":[],"leaf_tasks":[]},
                                   {"node_id":"n4","title":"delta","kind":"state","state":"running","sub_nodes":[],"leaf_tasks":[]}]}
                                """.formatted(planId);
        }

        private String completion(String members) {
            return "{\"plan_id\":\"" + planId + "\",\"outcome\":\"merged\"," + members + "}";
        }

        @Test
        @DisplayName("the tree says 'waiting' and 'not taken', never a wire name (CR2-090)")
        void treeSaysWords() throws Exception {
            serve("/api/v1/plans/" + planId + "/process", tree());

            int code = execute("plan", planId, "--print", "--all");
            var output = plain(out.toString());

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(output.contains("waiting   beta"), output),
                                () -> assertTrue(output.contains("not taken gamma"), output),
                                () -> assertTrue(output.contains(planId + " \u00b7 execute \u00b7 waiting for you"), output),
                                () -> assertFalse(output.contains("_"), output));
        }

        @Test
        @DisplayName("the German tree says its states in German (CR2-118)")
        void treeSaysGermanWords() throws Exception {
            serve("/api/v1/plans/" + planId + "/process", tree());

            int code = executeWithLocale("de", "plan", planId, "--print", "--all");
            var output = plain(out.toString());

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(output.contains("fertig"), output),
                                () -> assertTrue(output.contains("l\u00e4uft"), output),
                                () -> assertFalse(output.contains(" done "), output),
                                () -> assertFalse(output.contains(" running "), output));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"en", "de"})
        @DisplayName("the state column is as wide as the longest cell the tree prints: a repeated node and a task that"
                            + " waits for a slot move no title (CR2-044)")
        void stateColumnHoldsItsLongestCell(String locale) throws Exception {
            var first = "N" + Generators.letterStrings(6, 9).next();
            var second = "N" + Generators.letterStrings(6, 9).next();
            var third = "N" + Generators.letterStrings(6, 9).next();
            var waitingTask = "TASK-" + Generators.integers(100, 499).next();
            var runningTask = "TASK-" + Generators.integers(500, 999).next();
            var runs = Generators.integers(10, 99).next();
            serve("/api/v1/plans/" + planId + "/process", """
                                {"plan_id":"%s","current_phase":"execute","phase_state":"running",
                                 "nodes":[
                                   {"node_id":"n1","title":"%s","kind":"state","state":"done","run_count":%d,
                                    "sub_nodes":[],"leaf_tasks":[]},
                                   {"node_id":"n2","title":"%s","kind":"state","state":"running","sub_nodes":[],
                                    "leaf_tasks":[{"task_id":"%s","role":"tester","status":"waits_slot"},
                                                  {"task_id":"%s","role":"tester","status":"running"}]},
                                   {"node_id":"n3","title":"%s","kind":"state","state":"planned","sub_nodes":[],
                                    "leaf_tasks":[]}]}
                                """.formatted(planId, first, runs, second, waitingTask, runningTask, third));

            int code = executeWithLocale(locale, "plan", planId, "--print", "--all");
            var lines = plain(out.toString()).lines().toList();
            var nodeStarts = new ArrayList<Integer>();
            for (var title : List.of(first, second, third)) {
                nodeStarts.add(lines.stream().mapToInt(line -> line.indexOf(" " + title)).filter(start -> start > 0)
                                    .findFirst().orElse(-1));
            }
            var taskStarts = new ArrayList<Integer>();
            for (var task : List.of(waitingTask, runningTask)) {
                taskStarts.add(lines.stream().mapToInt(line -> line.indexOf(" " + task + " (")).filter(start -> start > 0)
                                    .findFirst().orElse(-1));
            }

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(nodeStarts.getFirst() > 0 && taskStarts.getFirst() > 0, out.toString()),
                                () -> assertEquals(1, nodeStarts.stream().distinct().count(), out.toString()),
                                () -> assertEquals(1, taskStarts.stream().distinct().count(), out.toString()),
                                () -> assertEquals(nodeStarts.getFirst() + 2, taskStarts.getFirst(),
                                                    "a task stands one level below its node, in the same columns: " + out));
        }

        @Test
        @DisplayName("a decision is its id and question, and below them the answer with who gave it and where (CR2-286)")
        void decisionNamesItsAnswer() throws Exception {
            var answer = "Rebase " + Generators.letterStrings(4, 8).next();
            var device = Generators.letterStrings(4, 8).next();
            serve("/api/v1/plans/" + planId + "/completion", completion("""
                                "decisions":[
                                  {"id":"Q-4","question":"Which base?","answer":"%s","by":"operator","channel":"web","device":"%s"},
                                  {"id":"Q-5","question":"Which test?","answer":"The fast one","by":"operator","channel":"cli"},
                                  {"id":"Q-6","question":"Keep it?","answer":"Yes","by":"delegated"}]
                                """.formatted(answer, device)));

            int code = execute("plan", "report", planId);
            var lines = out.toString().lines().map(String::strip).toList();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(lines.contains("Q-4 Which base?"), out.toString()),
                                () -> assertTrue(lines.contains(answer + " \u00b7 you, the web app (" + device + ")"),
                                                    out.toString()),
                                () -> assertTrue(lines.contains("The fast one \u00b7 you, the console"), out.toString()),
                                () -> assertTrue(lines.contains("Yes \u00b7 left to the plan"), out.toString()));
        }

        @Test
        @DisplayName("a German report without a pause says nothing of one, and a pause is 'pausiert' (CR2-276)")
        void germanReportWithoutPause() throws Exception {
            var times = "\"started_at\":\"2026-03-01T08:40:00Z\",\"ended_at\":\"2026-03-01T11:20:00Z\","
                                + "\"duration_seconds\":9600,\"paused_seconds\":";
            serve("/api/v1/plans/" + planId + "/completion", completion(times + "0"));

            int code = executeWithLocale("de", "plan", "report", planId);
            var without = out.toString();
            fixture.close();
            fixture = RuntimeFixture.create();
            PmOperatorTest.writeLiveRecord(fixture);
            out = new StringWriter();
            serve("/api/v1/plans/" + planId + "/completion", completion(times + "1200"));
            int pausedCode = executeWithLocale("de", "plan", "report", planId);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals(0, pausedCode, err.toString()),
                                () -> assertFalse(without.contains("von dir"), without),
                                () -> assertFalse(without.contains("\u00b7 keine"), without),
                                () -> assertTrue(out.toString().contains("\u00b7 20 min von dir pausiert"), out.toString()));
        }

        @Test
        @DisplayName("the head says when the plan ended as the moment, in the interface language (CR2-270)")
        void headSaysTheMoment() throws Exception {
            var ended = Instant.now().minus(Duration.ofDays(20 + Generators.integers(0, 40).next()));
            serve("/api/v1/plans/" + planId + "/completion", completion("\"ended_at\":\"" + ended + "\""));

            int code = executeWithLocale("de", "plan", "report", planId);
            var head = out.toString().lines().findFirst().orElse("");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertFalse(head.contains("d ago"), head),
                                () -> assertTrue(head.endsWith(Display.time("de", ended, Display.TimeStyle.SHORT,
                                                    Clock.systemDefaultZone())), head));
        }

        @Test
        @DisplayName("a plan that ended without a deliverable names no phase the runtime did not serve (CR2-266)")
        void noDeliverablesNamesNoPhase() throws Exception {
            serve("/api/v1/plans/" + planId + "/completion", completion("\"deliverables\":[]"));

            int code = execute("plan", "report", planId);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains("no deliverables yet"), out.toString()),
                                () -> assertFalse(out.toString().contains("refine"), out.toString()));
        }

        @Test
        @DisplayName("the token section labels its total, separates the waste from its share and words the coverage (CR2-111, CR2-268)")
        void tokenSectionIsWorded() throws Exception {
            startCompletionReportFixture();

            int code = execute("plan", "report", "fix-relay", "--tokens");
            var lines = out.toString().lines().map(String::strip).toList();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(lines.stream().anyMatch(line -> line.startsWith("Tokens ")
                                                    && line.contains("412 k") && line.contains("2 h 40 min")), out.toString()),
                                () -> assertTrue(lines.stream().anyMatch(line -> line.matches(
                                                    "Waste\\s+52 k tokens \\(13 % of measured\\)")), out.toString()),
                                () -> assertTrue(lines.stream().anyMatch(line -> line.matches(
                                                                        "Coverage\\s+3 of 41 tasks not measured: their worker was terminated")),
                                                    out.toString()));
        }

        @Test
        @DisplayName("a component the harness did not report reads 'not reported', never 0 (CR2-269)")
        void componentNotReported() throws Exception {
            serve("/api/v1/plans/" + planId + "/completion", completion("""
                                "tokens":{"total":38000,"input":35000,"output":3000,"floor":false,
                                  "coverage":{"total_tasks":1,"unmeasured":0,"workers":1,"models":1},
                                  "by_phase":[{"name":"refine","total":38000,"input":35000,"output":3000,"floor":false,
                                    "unmeasured":0,"components":{"input":25000,"cache_read":10000,"output":2500}}]}
                                """));

            int code = execute("plan", "report", planId, "--tokens", "--components");
            var output = out.toString();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(output.contains("cache read 10 k"), output),
                                () -> assertTrue(output.contains("cache write not reported"), output),
                                () -> assertTrue(output.contains("reasoning not reported"), output));
        }
    }

    private void serve(String path, String body) throws IOException {
        fixture.start((request, response) -> {
            if (path.equals(request.target())) {
                response.json(200, body);
            } else {
                response.send(404, null, "");
            }
        });
    }

    @Nested
    @DisplayName("plan <id> --task <task> on its activity body")
    class ActivityBody {

        private final String planId = Generators.letterStrings(6, 12).next();
        private final String taskId = Generators.letterStrings(6, 12).next();
        private final String path = "/api/v1/plans/" + planId + "/tasks/" + taskId + "/activity";

        @Test
        @DisplayName("prints a malformed activity body as it came")
        void malformedBodyFallsBack() throws Exception {
            var body = "{\"task_id\":\"" + taskId + "\",\"entries\":[";
            serve(path, body);

            int code = execute("plan", planId, "--task", taskId);
            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains(body), out.toString())
            );
        }

        @Test
        @DisplayName("does not hide a failure of the activity view behind the raw body")
        void viewFailureIsNotSwallowed() throws Exception {
            var failure = Generators.letterStrings(8, 16).next();
            var body = "{\"task_id\":\"" + taskId + "\",\"entries\":[]}";
            serve(path, body);
            var console = new FailingOnceWriter(out, taskId, failure);

            int code = execute(console, "plan", planId, "--task", taskId);
            var accepted = console.accepted();
            assertAll(
                                () -> assertEquals(PmOperator.EXIT_FAILURE, code, accepted),
                                () -> assertTrue(err.toString().contains(failure), err.toString()),
                                () -> assertFalse(accepted.contains(body), accepted)
            );
        }

        @Test
        @DisplayName("the activity head names the running state, never the template placeholder")
        void activityHeadNamesState() throws Exception {
            var body = "{\"task_id\":\"" + taskId + "\",\"role\":\"implement\",\"harness\":\"claude\","
                                + "\"model\":\"sonnet\",\"attempt\":1,\"duration_seconds\":60,"
                                + "\"tokens_so_far\":1200,\"entries\":[]}";
            serve(path, body);

            int code = execute("plan", planId, "--task", taskId);
            var text = out.toString();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(text.contains("running 1 min"), text),
                                () -> assertFalse(text.contains("{state}"), text)
            );
        }

        @Test
        @DisplayName("the activity head reads the selected task's status from the process tree")
        void activityHeadReadsTaskStatus() throws Exception {
            var processPath = "/api/v1/plans/" + planId + "/process";
            var activity = "{\"task_id\":\"" + taskId + "\",\"role\":\"implement\",\"harness\":\"claude\","
                                + "\"model\":\"sonnet\",\"attempt\":1,\"duration_seconds\":60,"
                                + "\"tokens_so_far\":1200,\"entries\":[]}";
            var process = "{\"plan_id\":\"" + planId + "\",\"title\":\"Plan\",\"current_phase\":\"execute\","
                                + "\"phase_state\":\"running\",\"nodes\":[{\"node_id\":\"execute\",\"title\":\"execute\","
                                + "\"kind\":\"phase\",\"state\":\"running\",\"leaf_tasks\":[{\"task_id\":\""
                                + taskId + "\",\"role\":\"implement\",\"harness\":\"claude\",\"model\":\"sonnet\","
                                + "\"attempt\":1,\"status\":\"done\"}]}]}";
            fixture.start((request, response) -> {
                if (path.equals(request.target())) {
                    response.json(200, activity);
                } else if (processPath.equals(request.target())) {
                    response.json(200, process);
                } else {
                    response.send(404, null, "");
                }
            });

            int code = execute("plan", planId, "--task", taskId);
            var text = out.toString();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(text.contains("done 1 min"), text),
                                () -> assertFalse(text.contains("running 1 min"), text)
            );
        }

        @Test
        @DisplayName("a model_differs entry names both models, and the head keeps the launch model")
        void modelDiffersNamesBothModels() throws Exception {
            var at = Instant.ofEpochSecond(Generators.integers(0, Integer.MAX_VALUE).next());
            var body = "{\"task_id\":\"" + taskId + "\",\"role\":\"implement\",\"harness\":\"claude\","
                                + "\"model\":\"sonnet\",\"attempt\":1,\"duration_seconds\":360,"
                                + "\"tokens_so_far\":48000,\"entries\":[{\"format_version\":1,\"seq\":9,\"attempt\":1,"
                                + "\"source\":\"server\",\"at\":\"" + at + "\","
                                + "\"kind\":\"model_differs\",\"launch_model\":\"sonnet\","
                                + "\"served_model\":\"sonnet-5.5\"}]}";
            serve(path, body);

            int code = execute("plan", planId, "--task", taskId);
            var text = out.toString();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(text.contains("implement \u00b7 claude sonnet \u00b7 attempt 1"),
                                                    "the head keeps the launch model: " + text),
                                () -> assertTrue(text.contains("answered by sonnet-5.5 instead of sonnet"), text),
                                () -> assertFalse(text.contains("answered by sonnet instead of sonnet"),
                                                    "the served model is never lost: " + text));
        }
    }

    @Nested
    @DisplayName("plan <id> on its process body")
    class ProcessBody {

        private final String planId = Generators.letterStrings(6, 12).next();
        private final String path = "/api/v1/plans/" + planId + "/process";

        @Test
        @DisplayName("prints a malformed process body as it came")
        void malformedBodyFallsBack() throws Exception {
            var body = "{\"plan_id\":\"" + planId + "\",\"nodes\":[";
            serve(path, body);

            int code = execute("plan", planId, "--print");
            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains(body), out.toString())
            );
        }

        @Test
        @DisplayName("does not hide a failure of the process view behind the raw body")
        void viewFailureIsNotSwallowed() throws Exception {
            var failure = Generators.letterStrings(8, 16).next();
            var body = "{\"plan_id\":\"" + planId + "\",\"nodes\":[]}";
            serve(path, body);
            var console = new FailingOnceWriter(out, planId, failure);

            int code = execute(console, "plan", planId, "--print");
            var accepted = console.accepted();
            assertAll(
                                () -> assertEquals(PmOperator.EXIT_FAILURE, code, accepted),
                                () -> assertTrue(err.toString().contains(failure), err.toString()),
                                () -> assertFalse(accepted.contains(body), accepted)
            );
        }

        @Test
        @DisplayName("a done and a failed task print the line the pre-PLAN-50 capture holds, with no implied outcome")
        void printedTaskRowsDropTheImpliedOutcome() throws Exception {
            var doneTask = "TASK-" + Generators.integers(1, 99).next();
            var failedTask = "TASK-" + Generators.integers(100, 199).next();
            var body = """
                                {"plan_id":"%s","current_phase":"execute","phase_state":"running",
                                 "nodes":[{"node_id":"n1","title":"phase execute","kind":"phase","state":"running",
                                   "leaf_tasks":[
                                     {"task_id":"%s","role":"implement","harness":"claude","model":"sonnet",
                                      "attempt":1,"status":"done","outcome":"success"},
                                     {"task_id":"%s","role":"module-tester","harness":"claude","model":"sonnet",
                                      "attempt":1,"status":"failed","outcome":"failure"}]}]}
                                """.formatted(planId, doneTask, failedTask);
            serve(path, body);

            int code = execute("plan", planId, "--print");
            var lines = out.toString().lines().toList();
            var doneLine = lines.stream().filter(line -> line.contains(doneTask)).findFirst().orElseThrow();
            var failedLine = lines.stream().filter(line -> line.contains(failedTask)).findFirst().orElseThrow();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertEquals("    " + Glyphs.CHECK + " done      " + doneTask
                                                    + " (implement)", plain(doneLine).stripTrailing()),
                                () -> assertEquals("    " + Glyphs.CROSS + " failed    " + failedTask
                                                    + " (module-tester)", plain(failedLine).stripTrailing()),
                                () -> assertFalse(plain(doneLine).contains("success"), doneLine),
                                () -> assertFalse(plain(failedLine).contains("failure"), failedLine));
        }

        @Test
        @DisplayName("names a phase and a sub-workflow before their titles and no other kind")
        void namesTheKindBeforeTheTitle() throws Exception {
            // the prefixes keep the three titles apart from each other
            var phaseTitle = "alpha" + Generators.letterStrings(4, 8).next().toLowerCase();
            var subTitle = "beta" + Generators.letterStrings(4, 8).next().toLowerCase();
            var stateTitle = "gamma" + Generators.letterStrings(4, 8).next().toLowerCase();
            var body = """
                                {"plan_id":"%s","current_phase":"execute","phase_state":"running",
                                 "nodes":[
                                   {"node_id":"n1","title":"%s","kind":"phase","state":"running","sub_nodes":[],"leaf_tasks":[]},
                                   {"node_id":"n2","title":"%s","kind":"sub_workflow","state":"pending","sub_nodes":[],"leaf_tasks":[]},
                                   {"node_id":"n3","title":"%s","kind":"state","state":"pending","sub_nodes":[],"leaf_tasks":[]}]}
                                """.formatted(planId, phaseTitle, subTitle, stateTitle);
            serve(path, body);

            int code = execute("plan", planId, "--print");
            var output = out.toString();
            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(output.contains(" phase " + phaseTitle), output),
                                () -> assertTrue(output.contains(" sub-workflow " + subTitle), output),
                                () -> assertTrue(output.contains(" " + stateTitle), output),
                                () -> assertFalse(output.contains("phase " + stateTitle), output),
                                () -> assertFalse(output.contains("sub-workflow " + stateTitle), output)
            );
        }
    }

    @Test
    @DisplayName("plan list lists running plans")
    void planList() throws Exception {
        var pausedId = "p-" + Generators.integers(100, 999).next();
        var pausedTitle = Generators.letterStrings(6, 12).next();
        fixture.start((request, response) -> {
            if ("/api/v1/plans".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, """
                                    {"plans":[
                                      {"id":"p-001","phase":"execute","state":"running","title":"Implement CLI"},
                                      {"id":"p-002","phase":"init","state":"waiting_for_you","title":"Setup Docs"},
                                      {"id":"%s","phase":"finalize","state":"paused","title":"%s"}
                                    ]}
                                    """.formatted(pausedId, pausedTitle));
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("plan");
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("Running Plans:")),
                            () -> assertTrue(output.contains("p-001")),
                            () -> assertTrue(output.contains("Implement CLI")),
                            () -> assertTrue(output.contains("p-002")),
                            () -> assertTrue(output.lines().anyMatch(line -> line.contains("p-001")
                                                && line.contains("execute") && line.contains("running")), output),
                            () -> assertTrue(output.lines().anyMatch(line -> line.contains("p-002")
                                                && line.contains("init") && line.contains("waiting for you")), output),
                            () -> assertTrue(output.lines().anyMatch(line -> line.contains(pausedId)
                                                && line.contains("finalize") && line.contains("paused")), output)
        );
    }

    @Test
    @DisplayName("an explicit non-positive or non-numeric --depth is refused at parse time")
    void depthMustBePositive() {
        int zero = execute("plan", "p-001", "--depth", "0");
        var zeroError = err.toString();
        err.getBuffer().setLength(0);
        int text = execute("plan", "p-001", "--depth", "two");
        assertAll(
                            () -> assertEquals(2, zero, zeroError),
                            () -> assertTrue(zeroError.contains("at least 1"), zeroError),
                            () -> assertEquals(2, text, err.toString()),
                            () -> assertTrue(err.toString().contains("at least 1"), err.toString())
        );
    }

    @Test
    @DisplayName("plan list reports no running plans when empty")
    void planListEmpty() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/plans".equals(request.target())) {
                response.json(200, "{\"plans\":[]}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("plan");
        assertEquals(0, code);
        assertTrue(out.toString().contains("No running plans."));
    }

    @Test
    @DisplayName("plan <id> reads the plan's process resource and draws its tree")
    void planDetail() throws Exception {
        var planId = Generators.letterStrings(6, 12).next();
        var taskId = "TASK-" + Generators.integers(1, 99).next();
        var server = fixture.start((request, response) -> {
            if (("/api/v1/plans/" + planId + "/process").equals(request.target())
                                && "GET".equals(request.method())) {
                response.json(200, """
                                    {"plan_id":"%s","current_phase":"execute","phase_state":"running",
                                     "nodes":[{"node_id":"execute","title":"phase execute","kind":"phase",
                                       "state":"running","sub_nodes":[],
                                       "leaf_tasks":[{"task_id":"%s","role":"implement","harness":"claude",
                                         "model":"sonnet","attempt":1,"status":"executing"}]}]}
                                    """.formatted(planId, taskId));
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("plan", planId, "--print");
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(output.contains(planId + " · execute · running"), output),
                            // a task at work draws the running glyph and says the plan view's word, not the wire's
                            () -> assertTrue(output.contains("▶ running   " + taskId + " (implement)"), output),
                            () -> assertTrue(server.requests().stream()
                                                                    .noneMatch(request -> ("/api/v1/plans/" + planId).equals(request.target())),
                                                server.requests().toString())
        );
    }

    @Test
    @DisplayName("plan <id> draws the flat project-and-plan line when the process names no epic")
    void planWithoutEpicDrawsTheFlatLine() throws Exception {
        var planId = Generators.letterStrings(6, 12).next();
        var projectId = Generators.letterStrings(6, 12).next();
        fixture.start((request, response) -> {
            if (("/api/v1/plans/" + planId + "/process").equals(request.target())
                                && "GET".equals(request.method())) {
                response.json(200, """
                                    {"plan_id":"%s","project_id":"%s","current_phase":"execute",
                                     "phase_state":"running","nodes":[]}
                                    """.formatted(planId, projectId));
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("plan", planId, "--print");
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(output.contains(projectId + " " + Glyphs.CHEVRON
                                                + " " + planId), output));
    }

    @Test
    @DisplayName("plan <id> reports not found on 404 and asks no other resource")
    void planDetailNotFound() throws Exception {
        var planId = Generators.letterStrings(6, 12).next();
        var server = fixture.start((request, response) -> response.send(404, null,
                            "{\"error\":\"scope_not_found\"}"));

        int code = execute("plan", planId, "--print");
        assertAll(
                            () -> assertEquals(1, code),
                            () -> assertTrue(TestText.plain(err.toString()).contains("No plan called " + planId),
                                                err.toString()),
                            () -> assertTrue(TestText.plain(err.toString())
                                                                    .contains("list the plans with pm-operator plans or pm-operator needs"),
                                                err.toString()),
                            () -> assertTrue(server.requests().stream()
                                                                    .noneMatch(request -> ("/api/v1/plans/" + planId).equals(request.target())),
                                                server.requests().toString())
        );
    }

    @Nested
    @DisplayName("plan report on what the runtime wrote")
    class ReportTexts {

        /** A colour sequence as JSON writes it: the parsed text carries the escape character. */
        private static final String ESC = "\\u001b[31m";

        private final String planId = Generators.letterStrings(6, 12).next();
        private final String pausedBy = Generators.letterStrings(6, 12).next();

        private String report() {
            return """
                                {"plan_id":"%1$s","outcome":"merged",
                                 "from":{"project":"pm%2$sx","epic":"ep%2$sic"},
                                 "started_at":"2026-03-01T08:40:00Z","ended_at":"2026-03-01T11:20:00Z",
                                 "duration_seconds":9600,"paused_seconds":1200,"paused_by":"%3$s",
                                 "deliverables":[{"title":"one","state":"do%2$sne"}],
                                 "replanning":[{"trigger":"the base moved","time":"09%2$s:55","change":"TASK-5 added"}],
                                 "decisions":[
                                   {"id":"Q-1%2$s","by":"delegated"},
                                   {"id":"Q-2","by":"quorum"},
                                   {"id":"Q-3","by":"withdrawn"},
                                   {"id":"Q-4","by":"operator","channel":"web"}],
                                 "tokens":{"total":1000,"input":900,"output":100,"floor":false,
                                   "coverage":{"total_tasks":2,"unmeasured":1,"reason":"term%2$sinated","workers":1,"models":1},
                                   "by_role":[{"name":"plan%2$sner","harness_model":"claude:opus-5.5",
                                     "total":1000,"input":900,"output":100,"floor":false,"unmeasured":0}]}}
                                """.formatted(planId, ESC, pausedBy);
        }

        private String render(String... extra) throws Exception {
            var path = "/api/v1/plans/" + planId + "/completion";
            serve(path, report());
            var args = new ArrayList<>(List.of("plan", "report", planId));
            args.addAll(List.of(extra));
            int code = execute(args.toArray(String[]::new));
            assertEquals(0, code, err.toString());
            return out.toString();
        }

        @Test
        @DisplayName("strips the control sequences of every text the runtime wrote")
        void stripsControlSequences() throws Exception {
            var output = render("--tokens");
            assertFalse(output.contains("\u001b"), output);
        }

        @Test
        @DisplayName("says the pause was the operator's and never prints the runtime's name for it")
        void pauseIsTheOperators() throws Exception {
            var zone = new OperatorContext(fixture.environment(), tempDir, true).clock().getZone();
            var fmt = DateTimeFormatter.ofPattern("HH:mm").withZone(zone);
            var expected = "2 h 40 min, " + fmt.format(Instant.parse("2026-03-01T08:40:00Z"))
                                + " to " + fmt.format(Instant.parse("2026-03-01T11:20:00Z"))
                                + " · paused 20 min by you";
            var output = render();
            assertAll(
                                () -> assertTrue(output.contains(expected), output),
                                () -> assertFalse(output.contains(pausedBy), output));
        }

        @Test
        @DisplayName("names how each decision was taken by the texts of the decision log")
        void decisionsByTheirRecord() throws Exception {
            var output = render();
            assertAll(
                                () -> assertTrue(output.lines().anyMatch(line -> "left to the plan".equals(line.strip())),
                                                    output),
                                () -> assertTrue(output.contains("Q-2" + System.lineSeparator()), output),
                                () -> assertTrue(output.lines().anyMatch(line -> "a quorum".equals(line.strip())), output),
                                () -> assertTrue(output.lines().anyMatch(line -> "withdrawn".equals(line.strip())), output),
                                () -> assertTrue(output.lines().anyMatch(line -> "you, the web app".equals(line.strip())),
                                                    output),
                                () -> assertFalse(output.contains("delegated"), output));
        }

        @Test
        @DisplayName("names an operator decision without a channel in the interface language")
        void operatorDecisionWithoutChannelInGerman() throws Exception {
            var path = "/api/v1/plans/" + planId + "/completion";
            serve(path, "{\"plan_id\":\"" + planId + "\",\"outcome\":\"merged\","
                                + "\"decisions\":[{\"id\":\"Q-9\",\"by\":\"operator\"}]}");
            var env = new HashMap<>(fixture.environment());
            env.put("LC_ALL", "de_DE.UTF-8");
            var context = new OperatorContext(env, tempDir, true);

            int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                                "plan", "report", planId);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().lines().anyMatch(line -> "du".equals(line.strip())),
                                                    out.toString()),
                                () -> assertFalse(out.toString().contains("(you)"), out.toString()));
        }

        @Test
        @DisplayName("shows a role's pin as recorded and stands in no effort")
        void pinWithoutEffort() throws Exception {
            var output = render("--tokens");
            assertAll(
                                () -> assertTrue(output.contains("claude:opus-5.5"), output),
                                () -> assertFalse(output.contains("· medium"), output));
        }
    }

    @Test
    @DisplayName("plan add starts a new plan from its sources")
    void planAdd() throws Exception {
        var outcome = StartTestSupport.run(StandardScenarios.START_SOURCES, null,
                            "plan", "add", "--project", "pm-mcp-clients", "--title", "Add relay feature",
                            "--id", "relay-feature", "--description", "relays messages",
                            "--document", "doc.md", "--issue", "42", "--copy", "--no-input");
        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("relay-feature has started"),
                                                outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("relays messages"), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("copied"), outcome.rendered()));
    }

    @Test
    @DisplayName("plan add with project opens the entry under that project")
    void planAddWithProject() throws Exception {
        var outcome = StartTestSupport.run(StandardScenarios.START_SOURCES, null,
                            "plan", "add", "--project", "pm-mcp-clients", "--title", "Project Plan",
                            "--description", "A project plan", "--no-input");
        assertAll(
                            () -> assertEquals(0, outcome.code(), outcome.rendered()),
                            () -> assertTrue(outcome.rendered().contains("project-plan has started"),
                                                outcome.rendered()));
    }

    @Test
    @DisplayName("plan add without a source stops at the sources with exit 3")
    void planAddWithoutASourceStops() throws Exception {
        var outcome = StartTestSupport.run(StandardScenarios.START_SOURCES, null,
                            "plan", "add", "--project", "pm-mcp-clients", "--no-input");

        assertAll(
                            () -> assertEquals(StartDialogue.EXIT_MISSING_INPUT, outcome.code()),
                            () -> assertTrue(outcome.rendered().contains("Needs a choice: --description <text>|--document <path>"), outcome.rendered()));
    }

    @Test
    @DisplayName("plan add reports a refused start with the action that fixes it and exit 1")
    void planAddRefused() throws Exception {
        var outcome = StartTestSupport.run(StandardScenarios.START_REFUSED, null,
                            "plan", "add", "--project", "pm-mcp-clients", "--entry", "ent-3f9a2c41", "--no-input");

        assertAll(
                            () -> assertEquals(1, outcome.code()),
                            () -> assertTrue(outcome.rendered().contains("is not ready"), outcome.rendered()));
    }

    @Test
    @DisplayName("plan pause pauses running plan")
    void planPause() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/plans/p-001/actions".equals(request.target())) {
                response.json(200, "{\"subject_id\":\"p-001\",\"subject_kind\":\"plan\",\"state\":\"running\","
                                    + "\"actions\":[{\"action\":\"pause\",\"available\":true}]}");
            } else if ("/api/v1/plans/p-001/actions/pause".equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"subject_id\":\"p-001\",\"subject_kind\":\"plan\",\"state\":\"running\",\"actions\":[]}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("plan", "pause", "p-001", "--now");
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(plain(out.toString()).contains("✓ p-001 paused"), out.toString())
        );
    }

    @Test
    @DisplayName("plan pause with after-task or after-phase")
    void planPauseAfter() throws Exception {
        var server = fixture.start((request, response) -> {
            if ("/api/v1/plans/p-001/actions".equals(request.target())) {
                response.json(200, "{\"subject_id\":\"p-001\",\"subject_kind\":\"plan\",\"state\":\"running\","
                                    + "\"actions\":[{\"action\":\"pause\",\"available\":true}]}");
            } else if ("/api/v1/plans/p-001/actions/pause".equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"subject_id\":\"p-001\",\"subject_kind\":\"plan\",\"state\":\"running\",\"actions\":[]}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("plan", "pause", "p-001", "--after-task");
        assertEquals(0, code);
        var req = server.requests().getLast();
        assertTrue(req.bodyText().contains("\"point\":\"task\""));
    }

    @Test
    @DisplayName("plan start resumes paused plan")
    void planStart() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/plans/p-001/actions".equals(request.target())) {
                response.json(200, "{\"subject_id\":\"p-001\",\"subject_kind\":\"plan\",\"state\":\"running\","
                                    + "\"actions\":[{\"action\":\"start\",\"available\":true}]}");
            } else if ("/api/v1/plans/p-001/actions/start".equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, "{\"subject_id\":\"p-001\",\"subject_kind\":\"plan\",\"state\":\"running\",\"actions\":[]}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("plan", "start", "p-001");
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(plain(out.toString()).contains("✓ p-001 started"), out.toString())
        );
    }

    @Nested
    @DisplayName("plan cancel|abandon with --close-pr and --keep-pr")
    class PullRequestFlags {

        private static final String EXCLUSIVE = "--close-pr and --keep-pr are mutually exclusive.";

        private final String planId = Generators.letterStrings(6, 12).next();
        private final String reason = Generators.letterStrings(8, 16).next();

        private FakeRuntimeServer serveEnd(String verb) throws IOException {
            var path = "/api/v1/plans/" + planId + "/" + verb;
            return fixture.start((request, response) -> {
                if (path.equals(request.target()) && "POST".equals(request.method())) {
                    response.json(200, "{\"ok\":true}");
                } else {
                    response.send(404, null, "");
                }
            });
        }

        @Test
        @DisplayName("plan cancel with both flags is a usage error and sends nothing")
        void cancelRejectsBoth() throws Exception {
            var server = serveEnd("cancel");

            int code = execute("plan", "cancel", planId, "--reason", reason, "--close-pr", "--keep-pr");
            assertAll(
                                () -> assertEquals(2, code, err.toString()),
                                () -> assertTrue(err.toString().contains(EXCLUSIVE), err.toString()),
                                () -> assertTrue(server.requests().isEmpty(), server.requests().toString())
            );
        }

        @Test
        @DisplayName("plan abandon with both flags is a usage error and sends nothing")
        void abandonRejectsBoth() throws Exception {
            var server = serveEnd("abandon");

            int code = execute("plan", "abandon", planId, "--reason", reason, "--keep-pr", "--close-pr");
            assertAll(
                                () -> assertEquals(2, code, err.toString()),
                                () -> assertTrue(err.toString().contains(EXCLUSIVE), err.toString()),
                                () -> assertTrue(server.requests().isEmpty(), server.requests().toString())
            );
        }
    }

    @Test
    @DisplayName("plan chat communicates with plan")
    void planChat() throws Exception {
        var answered = new AtomicBoolean();
        var emptyChat = """
                            {"id":"C-1","subject":{"kind":"plan","id":"p-001"},
                             "role":{"name":"replan","model":"sonnet"},"scope":"plan","state":"chat.turn",
                             "context":{"knows":[],"as_of":"2026-10-16T10:00:00Z"},"turns":[]}
                            """;
        var chat = """
                            {"id":"C-1","subject":{"kind":"plan","id":"p-001"},
                             "role":{"name":"replan","model":"sonnet"},"scope":"plan","state":"chat.turn",
                             "context":{"knows":[],"as_of":"2026-10-16T10:00:00Z"},"turns":[
                               {"turn_id":"T-1","kind":"message","author":"operator","status":"complete",
                                "format":"plain","untrusted":false,"text":"hello plan","steps":[],"refs":[],
                                "at":"2026-10-16T10:00:00Z"},
                               {"turn_id":"T-2","kind":"message","author":"replan","status":"complete",
                                "format":"markdown","untrusted":false,"model":"sonnet",
                                "text":"the chat answered from the runtime","steps":[],"refs":[],
                                "at":"2026-10-16T10:01:00Z"}]}
                            """;
        fixture.start((request, response) -> {
            if ("/api/v1/plans/p-001/actions".equals(request.target())) {
                response.json(200, "{\"subject_id\":\"p-001\",\"subject_kind\":\"plan\",\"state\":\"running\","
                                    + "\"actions\":[{\"action\":\"chat\",\"available\":true}]}");
            } else if ("/api/v1/plans/p-001/chat/turns".equals(request.target()) && "POST".equals(request.method())
                                && request.bodyText().contains("hello plan")) {
                answered.set(true);
                response.json(202, "{\"turn_id\":\"T-1\"}");
            } else if ("/api/v1/plans/p-001/chat".equals(request.target())) {
                response.json(200, "POST".equals(request.method()) ? emptyChat : chat);
            } else {
                response.send(404, null, "");
            }
        });
        var typed = "hello plan\n\n".getBytes(StandardCharsets.UTF_8);
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(new ByteArrayInputStream(typed), new ByteArrayOutputStream()),
                            null);

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                            "plan", "chat", "p-001");
        assertEquals(0, code, err.toString());
        assertTrue(answered.get(), "the message was not sent as a chat turn");
        // The reply the runtime wrote is printed; the operator's own message is not the proof.
        assertTrue(out.toString().contains("the chat answered from the runtime"), out.toString());
    }

    @Test
    @DisplayName("plan report renders completion report or refusal when running")
    void planReport() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/plans/p-001/completion".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "Completion Report: p-001 SUCCESS (3 tasks, 25m)");
            } else if ("/api/v1/plans/p-running/completion".equals(request.target())) {
                response.send(409, null, "act_not_available");
            } else {
                response.send(404, null, "");
            }
        });

        int codeSuccess = execute("plan", "report", "p-001");
        assertAll(
                            () -> assertEquals(0, codeSuccess),
                            () -> assertTrue(out.toString().contains("Completion Report: p-001"))
        );

        int codeRunning = execute("plan", "report", "p-running");
        assertAll(
                            () -> assertEquals(1, codeRunning),
                            () -> assertTrue(err.toString().contains("p-running is running; its completion report follows when it ends"),
                                                err.toString())
        );
    }

    private void startCompletionReportFixture() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/plans/fix-relay/completion".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, COMPLETION_REPORT);
            } else {
                response.send(404, null, "");
            }
        });
    }

    @Test
    @DisplayName("plan report says the end is unknown when the report carries no end time")
    void planReportWithoutEndTime() throws Exception {
        var planId = "plan-" + Generators.integers(1, 9999).next();
        fixture.start((request, response) -> {
            if (("/api/v1/plans/" + planId + "/completion").equals(request.target())) {
                response.json(200, "{\"plan_id\":\"" + planId + "\",\"outcome\":\"no_change\"}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("plan", "report", planId);
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains(planId + " · completion report · no change · unknown"), output));
    }

    @Test
    @DisplayName("plan report renders the structured completion report")
    void planReportStructured() throws Exception {
        startCompletionReportFixture();

        int code = execute("plan", "report", "fix-relay");
        // The number is a hyperlink on this terminal; the head is read by its labels.
        var output = TestText.unlinked(out.toString());
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("fix-relay · completion report · merged · #214 · today 11:20")),
                            () -> assertTrue(output.contains("in pm-mcp-clients › relay-hardening")),
                            () -> assertTrue(output.contains("3 of 3 done")),
                            () -> assertTrue(output.contains("cursor write order")),
                            () -> assertTrue(output.contains("after the base moved (09:55): TASK-5 added")),
                            () -> assertTrue(output.contains("plan report fix-relay --tokens"))
        );
    }

    @Test
    @DisplayName("plan report renders completion report in German through the catalogue")
    void planReportInGerman() throws Exception {
        startCompletionReportFixture();

        int code = executeWithLocale("de", "plan", "report", "fix-relay");
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("Abschlussbericht"), output),
                            () -> assertTrue(output.contains("zusammengeführt"), output),
                            () -> assertTrue(output.contains("Ergebnis"), output),
                            () -> assertTrue(output.contains("Grund"), output),
                            () -> assertTrue(output.contains("Entscheidungen"), output),
                            () -> assertTrue(output.contains("Eigene Entscheidungen"), output),
                            () -> assertTrue(output.contains("Änderungskarte"), output),
                            () -> assertFalse(output.contains("completion report"), output),
                            () -> assertFalse(output.contains("Outcome"), output),
                            () -> assertFalse(output.contains("Reason"), output),
                            () -> assertFalse(output.contains("Own calls"), output),
                            () -> assertFalse(output.contains("Change map"), output)
        );
    }

    @Test
    @DisplayName("plan report renders the plan's own calls and its change map")
    void planReportOwnCallsAndChangeMap() throws Exception {
        startCompletionReportFixture();

        int code = execute("plan", "report", "fix-relay");
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("Own calls")),
                            () -> assertTrue(output.contains("shortcut")),
                            () -> assertTrue(output.contains("limit single subscriber")),
                            () -> assertTrue(output.contains("ends when a second subscriber connects")),
                            () -> assertTrue(output.contains("conflicts with the transport test")),
                            () -> assertTrue(output.contains("design call")),
                            () -> assertTrue(output.contains("Change map")),
                            () -> assertTrue(output.contains("partial · cause: the vendored tree is not tracked")),
                            () -> assertTrue(output.contains("relay -> cursor"))
        );
    }

    @Test
    @DisplayName("plan report --tokens renders the token breakdown")
    void planReportTokens() throws Exception {
        startCompletionReportFixture();

        int code = execute("plan", "report", "fix-relay", "--tokens");
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("By phase")),
                            () -> assertTrue(output.contains("refine")),
                            () -> assertTrue(output.contains("By role")),
                            () -> assertTrue(output.contains("planner")),
                            () -> assertTrue(output.contains("claude:opus-5.5")),
                            () -> assertTrue(output.contains("Waste")),
                            () -> assertTrue(output.contains("13 % of measured")),
                            () -> assertTrue(output.contains("raw components: plan report fix-relay --tokens --components"))
        );
    }

    @Test
    @DisplayName("plan report --tokens --components renders the raw components")
    void planReportComponents() throws Exception {
        startCompletionReportFixture();

        int code = execute("plan", "report", "fix-relay", "--tokens", "--components");
        var output = out.toString();
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(output.contains("input")),
                            () -> assertTrue(output.contains("cache read")),
                            () -> assertTrue(output.contains("output")),
                            () -> assertTrue(output.contains("reasoning"))
        );
    }

    @Test
    @DisplayName("plan report reports running plan with 409 conflict")
    void planReportRunning() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/plans/running-plan/completion".equals(request.target())) {
                response.json(409, """
                                    {"error":"act_not_available","state":"running"}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("plan", "report", "running-plan");
        assertEquals(1, code);
        assertTrue(err.toString().contains("running-plan is running"), err.toString());
        assertFalse(out.toString().contains("running-plan is running"), out.toString());
    }

    @Test
    @DisplayName("plan report names a paused plan with the catalogue word in en and de, never the wire token (TE-218)")
    void planReportPausedNamesCatalogueWord() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/plans/fix-relay/completion".equals(request.target())) {
                response.json(409, "{\"error\":\"act_not_available\",\"state\":\"paused\"}");
            } else {
                response.send(404, null, "");
            }
        });

        var english = executeWithLocale("en_US.UTF-8", "plan", "report", "fix-relay");
        var englishErr = err.toString();
        err.getBuffer().setLength(0);
        var german = executeWithLocale("de_DE.UTF-8", "plan", "report", "fix-relay");
        var germanErr = err.toString();

        assertAll(
                            () -> assertEquals(1, english, englishErr),
                            () -> assertTrue(englishErr.contains("fix-relay is paused;"), englishErr),
                            () -> assertEquals(1, german, germanErr),
                            () -> assertTrue(germanErr.contains("fix-relay: pausiert;"), germanErr),
                            () -> assertFalse(germanErr.contains("fix-relay ist paused"), germanErr));
    }

    @ParameterizedTest(name = "409 state {0} in {1} names {2}")
    @CsvSource({
                        "running,en_US.UTF-8,running",
                        "running,de_DE.UTF-8,l\u00e4uft",
                        "pausing,de_DE.UTF-8,h\u00e4lt an",
                        "waiting,en_US.UTF-8,waiting for you",
                        "held,de_DE.UTF-8,aufgehalten",
                        "staged,de_DE.UTF-8,vorgesehen",
                        "planned,en_US.UTF-8,planned",
                        "done,de_DE.UTF-8,fertig",
                        "ended,en_US.UTF-8,ended",
                        "failed,de_DE.UTF-8,fehlgeschlagen"
    })
    @DisplayName("plan report names each known state from the catalogue, never the bare wire token (TE-218)")
    void planReportStateNamesCatalogueWord(String state, String locale, String word) throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/plans/fix-relay/completion".equals(request.target())) {
                response.json(409, "{\"error\":\"act_not_available\",\"state\":\"" + state + "\"}");
            } else {
                response.send(404, null, "");
            }
        });

        var code = executeWithLocale(locale, "plan", "report", "fix-relay");
        var text = err.toString();

        assertAll(
                            () -> assertEquals(1, code, text),
                            () -> assertTrue(text.contains(word), text),
                            () -> assertFalse(text.contains("in state " + state), text));
    }

    @Test
    @DisplayName("plan report prints an unknown state under a catalogue label, never bare (TE-218)")
    void planReportUnknownStateCarriesCatalogueLabel() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/plans/fix-relay/completion".equals(request.target())) {
                response.json(409, "{\"error\":\"act_not_available\",\"state\":\"quiescing\"}");
            } else {
                response.send(404, null, "");
            }
        });

        var code = executeWithLocale("en_US.UTF-8", "plan", "report", "fix-relay");
        var text = err.toString();

        assertAll(
                            () -> assertEquals(1, code, text),
                            () -> assertTrue(text.contains("in state quiescing"), text));
    }

    @Test
    @DisplayName("plan report reports 404 when plan not found")
    void planReportNotFound() throws Exception {
        fixture.start((request, response) -> response.send(404, null, "{\"error\":\"scope_not_found\"}"));

        int code = execute("plan", "report", "non-existent");
        assertEquals(1, code);
        assertTrue(err.toString().contains("This entry does not exist"), err.toString());
    }

    @Test
    @DisplayName("plan report falls back to raw text for non-JSON 200")
    void planReportRawText() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/plans/plain-plan/completion".equals(request.target())) {
                response.send(200, "text/plain", "Raw completion report text");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("plan", "report", "plain-plan");
        assertEquals(0, code);
        assertTrue(out.toString().contains("Raw completion report text"));
    }

    @Nested
    @DisplayName("plan <id> --changes on the mock")
    class Changes {

        @Test
        @DisplayName("prints the list as designed, with the capture's head and the plan's figures")
        void printsTheList() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                int code = executeOn(runtime, "plan", "fix-relay", "--changes");
                var text = out.toString();

                assertAll(
                                    () -> assertEquals(0, code, err.toString()),
                                    () -> assertTrue(text.contains("fix-relay \u203a changes \u00b7 at 9f3c2ab"
                                                        + " \u00b7 16 files \u00b7 +340 \u221227 \u00b7 2 unplanned"), text),
                                    () -> assertTrue(text.contains("A  pm-api/src/main/java/de/planmarshall/api/changes"
                                                        + "/PlanChangeFile.java"), text),
                                    () -> assertTrue(text.contains("+54"), text),
                                    () -> assertTrue(text.contains("R  pm-api/src/test/java/de/planmarshall/api/changes"
                                                        + "/PlanChangesContractTest.java"), text),
                                    () -> assertTrue(text.contains("\u2190 pm-api/src/test/java/de/planmarshall/api"
                                                        + "/overview/PlanChangesContractTest.java"), text),
                                    () -> assertTrue(text.contains("binary"), text),
                                    () -> assertEquals(2, text.lines()
                                                                            .filter(line -> line.length() > 1
                                                                                                && (line.contains("scenarios/running-work.json") || line.contains("pm-web-app/src/lib/plan-changes.ts"))
                                                                                                && line.contains("unplanned"))
                                                                            .count(),
                                                        "the two files beyond the plan's footprint are marked"),
                                    () -> assertTrue(text.contains("doc/design/shared/plan-changes.svg"), text));
            }
        }

        @Test
        @DisplayName("prints one file's hunks, and a planted control sequence in a line is removed")
        void printsOneFile() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                int code = executeOn(runtime, "plan", "fix-relay", "--changes",
                                    "--file", "pm-web-app/src/lib/plan-changes.ts");
                var text = out.toString();

                assertAll(
                                    () -> assertEquals(0, code, err.toString()),
                                    () -> assertTrue(text.contains("-export const tabs = [];"), text),
                                    () -> assertTrue(text.contains("+export const tabs = ['changes'];"), text),
                                    () -> assertTrue(text.contains("+// the plan's changes, read from the runtime"),
                                                        text),
                                    () -> assertFalse(text.contains("\u001b"), "no control sequence survives"),
                                    () -> assertFalse(text.contains("pm-api/\u2026/changes/PlanChangeFile.java"),
                                                        "one file's hunks, never the whole list"));
            }
        }

        @Test
        @DisplayName("not_captured prints its text, also for a file of that plan")
        void printsNotCaptured() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var noFile = executeOn(runtime, "plan", "drop-legacy-api", "--changes");
                var listText = out.toString();
                out.getBuffer().setLength(0);
                var withFile = executeOn(runtime, "plan", "drop-legacy-api", "--changes", "--file", "a/B.java");
                var fileText = out.toString();

                assertAll(
                                    () -> assertEquals(0, noFile, err.toString()),
                                    () -> assertTrue(listText.contains("No changes captured yet"), listText),
                                    () -> assertEquals(0, withFile, err.toString()),
                                    () -> assertTrue(fileText.contains("No changes captured yet"),
                                                        "a file of that plan is its state's text, never a transport error"));
            }
        }

        @Test
        @DisplayName("unavailable refuses on stderr with exit 1, and not_captured is a state on stdout")
        void printsUnavailableAndUnknown() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var unavailable = executeOn(runtime, "plan", "docs-typo", "--changes");
                var unavailableOut = out.toString();
                var unavailableErr = err.toString();
                out.getBuffer().setLength(0);
                err.getBuffer().setLength(0);
                var notCaptured = executeOn(runtime, "plan", "drop-legacy-api", "--changes");
                var notCapturedOut = out.toString();
                out.getBuffer().setLength(0);
                err.getBuffer().setLength(0);
                var unknown = executeOn(runtime, "plan", "not-a-plan", "--changes");

                assertAll(
                                    () -> assertEquals(1, unavailable, out.toString() + err),
                                    () -> assertTrue(unavailableErr.contains(
                                                        "The changes are no longer in the repository"), unavailableErr),
                                    () -> assertFalse(unavailableOut.contains(
                                                        "The changes are no longer in the repository"), unavailableOut),
                                    () -> assertEquals(0, notCaptured, err.toString()),
                                    () -> assertTrue(notCapturedOut.contains("No changes captured yet"),
                                                        notCapturedOut),
                                    () -> assertEquals(1, unknown, err.toString()),
                                    () -> assertTrue(TestText.plain(err.toString()).contains("\u2717 This entry does not exist"),
                                                        err.toString()),
                                    () -> assertTrue(err.toString().contains(
                                                                            "No plan, epic, decision, report or entry carries this id."),
                                                        err.toString()),
                                    () -> assertTrue(err.toString().contains(
                                                                            "\u2192 Check the id or pick the entry from the list again."),
                                                        err.toString()),
                                    () -> assertFalse(err.toString().contains("Plan not-a-plan not found."),
                                                        "the English literal is gone: " + err));
            }
        }

        @Test
        @DisplayName("a file the held list does not name is not found, never a silent success")
        void refusesAFileOutsideTheList() throws Exception {
            var list = "{\"plan_id\":\"fix-relay\",\"state\":\"captured\",\"head\":\"9f3c2ab41d7e\","
                                + "\"base_ref\":\"main\",\"files\":[{\"path\":\"a/B.java\",\"status\":\"added\","
                                + "\"added\":1,\"removed\":0,\"binary\":false,\"unplanned\":false}]}";
            var file = "{\"path\":\"a/C.java\",\"hunks\":[],\"binary\":false,\"truncated\":false}";
            fixture.start((request, response) -> {
                if ("/api/v1/plans/fix-relay/changes".equals(request.target())) {
                    response.json(200, list);
                } else if (request.target().startsWith("/api/v1/plans/fix-relay/changes/file?")) {
                    response.json(200, file);
                } else {
                    response.send(404, null, "");
                }
            });

            int code = execute("plan", "fix-relay", "--changes", "--file", "a/C.java");

            assertAll(
                                () -> assertEquals(1, code, err.toString()),
                                () -> assertTrue(err.toString().contains("No such file in the plan's changes: a/C.java"),
                                                    err.toString()),
                                () -> assertFalse(out.toString().contains("No such file in the plan's changes"),
                                                    out.toString()));
        }

        @Test
        @DisplayName("a file the held list does not name is not found, in German too")
        void refusesAFileOutsideTheListInGerman() throws Exception {
            var list = "{\"plan_id\":\"fix-relay\",\"state\":\"captured\",\"head\":\"9f3c2ab41d7e\","
                                + "\"base_ref\":\"main\",\"files\":[{\"path\":\"a/B.java\",\"status\":\"added\","
                                + "\"added\":1,\"removed\":0,\"binary\":false,\"unplanned\":false}]}";
            var file = "{\"path\":\"a/C.java\",\"hunks\":[],\"binary\":false,\"truncated\":false}";
            fixture.start((request, response) -> {
                if ("/api/v1/plans/fix-relay/changes".equals(request.target())) {
                    response.json(200, list);
                } else if (request.target().startsWith("/api/v1/plans/fix-relay/changes/file?")) {
                    response.json(200, file);
                } else {
                    response.send(404, null, "");
                }
            });

            int code = executeWithLocale("de", "plan", "fix-relay", "--changes", "--file", "a/C.java");

            assertAll(
                                () -> assertEquals(1, code, err.toString()),
                                () -> assertTrue(err.toString().contains(
                                                                        "Keine solche Datei in den \u00c4nderungen des Plans: a/C.java"),
                                                    err.toString()));
        }

        @Test
        @DisplayName("a binary file answers its row, never a missing file")
        void printsABinaryRow() throws Exception {
            var list = "{\"plan_id\":\"fix-relay\",\"state\":\"captured\",\"head\":\"9f3c2ab41d7e\","
                                + "\"base_ref\":\"main\",\"files\":[{\"path\":\"doc/relay.png\",\"status\":\"modified\","
                                + "\"added\":0,\"removed\":0,\"binary\":true,\"unplanned\":false}]}";
            fixture.start((request, response) -> {
                if ("/api/v1/plans/fix-relay/changes".equals(request.target())) {
                    response.json(200, list);
                } else {
                    response.send(404, null, "");
                }
            });

            int code = execute("plan", "fix-relay", "--changes", "--file", "doc/relay.png");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains("B  doc/relay.png"), out.toString()),
                                () -> assertTrue(out.toString().contains("binary"), out.toString()),
                                () -> assertFalse(out.toString().contains("No such file"), out.toString()));
        }

        @Test
        @DisplayName("a path with two spaces in a row stands in its own field, unpadded, and feeds --file")
        void printedPathKeepsASpacedPathWhole() throws Exception {
            var planId = Generators.letterStrings(6, 10).next();
            var first = Generators.letterStrings(3, 6).next();
            var second = Generators.letterStrings(3, 6).next();
            var path = "doc/" + first + "  " + second + ".txt";
            var listPath = "/api/v1/plans/" + planId + "/changes";
            fixture.start((request, response) -> {
                if (listPath.equals(request.target())) {
                    response.json(200, "{\"plan_id\":\"" + planId + "\",\"state\":\"captured\","
                                        + "\"head\":\"9f3c2ab41d7e\",\"base_ref\":\"main\",\"files\":["
                                        + "{\"path\":\"" + path + "\",\"status\":\"modified\",\"added\":1,"
                                        + "\"removed\":0,\"binary\":false,\"unplanned\":false}]}");
                } else if (request.target().contains("/changes/file")) {
                    response.json(200, "{\"path\":\"" + path + "\",\"hunks\":[{\"old_start\":1,\"old_len\":1,"
                                        + "\"new_start\":1,\"new_len\":1,\"lines\":[{\"kind\":\"context\","
                                        + "\"text\":\"x\"}]}],\"binary\":false,\"truncated\":false}");
                } else {
                    response.send(404, null, "");
                }
            });

            var listCode = execute("plan", planId, "--changes");
            var listText = out.toString();
            var printed = printedFieldOf(listText);
            out.getBuffer().setLength(0);
            err.getBuffer().setLength(0);
            var fileCode = execute("plan", planId, "--changes", "--file", printed);

            assertAll(
                                () -> assertEquals(0, listCode, listText),
                                () -> assertEquals(path, printed,
                                                    "the path stands in its own field, unpadded: " + listText),
                                () -> assertEquals(0, fileCode, err.toString()),
                                () -> assertTrue(out.toString().contains("@@"), out.toString()));
        }

        /**
         * @param text the list the one-shot printed
         * @return the path field of its only row, as the operator would copy it: the field between the
         *         row's mark and its counts, never stripped of what the path carries
         */
        private static String printedFieldOf(String text) {
            var line = text.lines().filter(candidate -> candidate.contains("  "))
                                .filter(candidate -> candidate.contains(".txt"))
                                .findFirst()
                                .orElseThrow(() -> new AssertionError("no file row: " + text));
            var start = line.indexOf("  ") + 2;
            var end = line.indexOf("  +", start);
            return line.substring(start, end);
        }

        @Test
        @DisplayName("the path the list prints is the one --file accepts")
        void printedPathFeedsTheFile() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var listCode = executeOn(runtime, "plan", "fix-relay", "--changes");
                var listText = out.toString();
                var printed = printedPathOf(listText, "plan-changes.ts");
                out.getBuffer().setLength(0);
                err.getBuffer().setLength(0);

                int fileCode = executeOn(runtime, "plan", "fix-relay", "--changes", "--file", printed);

                assertAll(
                                    () -> assertEquals(0, listCode, listText),
                                    () -> assertTrue(printed.split("/").length >= 4,
                                                        "a path of four or more segments: " + printed),
                                    () -> assertEquals(0, fileCode, err.toString()),
                                    () -> assertTrue(out.toString().contains("@@"), out.toString()),
                                    () -> assertFalse(out.toString().contains("No such file"), out.toString()));
            }
        }

        /**
         * @param text the list the one-shot printed
         * @param name the file's last segment
         * @return the path the printed row carries, as the operator would copy it
         */
        private static String printedPathOf(String text, String name) {
            return text.lines()
                                .filter(line -> line.contains(name))
                                .findFirst()
                                .map(line -> {
                                    var rest = line.strip().substring(1).strip();
                                    var counts = rest.indexOf("  +");
                                    return counts > 0 ? rest.substring(0, counts).strip() : rest;
                                })
                                .orElseThrow(() -> new AssertionError("no row names " + name + ": " + text));
        }

        @Test
        @DisplayName("the piped hunks keep their tabs and carry one ASCII marker, so they feed patch")
        void printsPipedHunksWithTabsAndOneMarker() throws Exception {
            var planId = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
            var head = Generators.letterStrings(6, 12).next().toLowerCase(Locale.ROOT);
            var path = Generators.letterStrings(2, 5).next() + "/" + Generators.letterStrings(2, 6).next() + ".java";
            var removedText = Generators.letterStrings(4, 16).next();
            var addedText = Generators.letterStrings(4, 16).next();
            var list = "{\"plan_id\":\"" + planId + "\",\"state\":\"captured\",\"head\":\"" + head + "\","
                                + "\"base_ref\":\"main\",\"files\":[{\"path\":\"" + path + "\",\"status\":\"modified\","
                                + "\"added\":1,\"removed\":1,\"binary\":false,\"unplanned\":false}]}";
            var file = "{\"path\":\"" + path + "\",\"hunks\":[{\"old_start\":1,\"old_len\":1,\"new_start\":1,"
                                + "\"new_len\":1,\"lines\":[{\"kind\":\"removed\",\"text\":\"\\t" + removedText + "\"},"
                                + "{\"kind\":\"added\",\"text\":\"\\t" + addedText + "\"}]}],\"binary\":false,"
                                + "\"truncated\":false}";
            fixture.start((request, response) -> {
                if (("/api/v1/plans/" + planId + "/changes").equals(request.target())) {
                    response.json(200, list);
                } else if (request.target().startsWith("/api/v1/plans/" + planId + "/changes/file?")) {
                    response.json(200, file);
                } else {
                    response.send(404, null, "");
                }
            });

            int code = execute("plan", planId, "--changes", "--file", path);
            var lines = out.toString().lines().toList();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(lines.contains("-\t" + removedText), out.toString()),
                                () -> assertTrue(lines.contains("+\t" + addedText), out.toString()),
                                () -> assertFalse(lines.stream().anyMatch(line -> line.startsWith("  ")),
                                                    "no indent before a hunk line: " + out));
        }

        @Test
        @DisplayName("a captured list with no files prints its text, in both languages")
        void printsTheEmptyList() throws Exception {
            var planId = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
            var head = Generators.letterStrings(6, 12).next().toLowerCase(Locale.ROOT);
            var list = "{\"plan_id\":\"" + planId + "\",\"state\":\"captured\",\"head\":\"" + head + "\","
                                + "\"base_ref\":\"main\",\"files\":[]}";
            fixture.start((request, response) -> {
                if (("/api/v1/plans/" + planId + "/changes").equals(request.target())) {
                    response.json(200, list);
                } else {
                    response.send(404, null, "");
                }
            });

            var enCode = execute("plan", planId, "--changes");
            var enText = out.toString();
            out.getBuffer().setLength(0);
            err.getBuffer().setLength(0);
            var deCode = executeWithLocale("de", "plan", planId, "--changes");
            var deText = out.toString();

            assertAll(
                                () -> assertEquals(0, enCode, err.toString()),
                                () -> assertTrue(enText.contains("No files changed"), enText),
                                () -> assertEquals(0, deCode, ""),
                                () -> assertTrue(deText.contains("Keine Dateien ge\u00e4ndert"), deText));
        }

        @Test
        @DisplayName("a blank --file is refused on stderr, as a blank --plan is")
        void refusesABlankFile() throws Exception {
            var planId = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
            var requests = new ArrayList<String>();
            fixture.start((request, response) -> {
                requests.add(request.method() + " " + request.target());
                response.send(404, null, "");
            });

            int code = execute("plan", planId, "--changes", "--file", "");

            assertAll(
                                () -> assertEquals(2, code, out.toString() + err),
                                () -> assertTrue(err.toString().contains("--file needs a path."), err.toString()),
                                () -> assertEquals("", out.toString()),
                                () -> assertTrue(requests.isEmpty(), requests.toString()));
        }

        @Test
        @DisplayName("--changes with another mode is refused on stderr, never silently won")
        void refusesConflictingModes() throws Exception {
            var planId = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
            var taskId = "TASK-" + Generators.integers(1, 99).next();
            var filePath = Generators.letterStrings(2, 5).next() + "/" + Generators.letterStrings(2, 6).next() + ".java";
            var requests = new ArrayList<String>();
            fixture.start((request, response) -> {
                requests.add(request.method() + " " + request.target());
                response.send(404, null, "");
            });

            int tokens = execute("plan", planId, "--changes", "--tokens");
            var tokensErr = err.toString();
            out.getBuffer().setLength(0);
            err.getBuffer().setLength(0);
            int activity = execute("plan", planId, "--changes", "--activity", taskId);
            out.getBuffer().setLength(0);
            err.getBuffer().setLength(0);
            int components = execute("plan", planId, "--changes", "--components");
            var componentsErr = err.toString();
            out.getBuffer().setLength(0);
            err.getBuffer().setLength(0);
            int watch = execute("plan", planId, "--changes", "--watch");
            var watchErr = err.toString();
            out.getBuffer().setLength(0);
            err.getBuffer().setLength(0);
            int file = execute("plan", planId, "--file", filePath, "--tokens");
            var fileErr = err.toString();

            assertAll(
                                () -> assertEquals(2, tokens, out.toString()),
                                () -> assertTrue(tokensErr.contains("--changes cannot be combined"), tokensErr),
                                () -> assertEquals(2, activity, out.toString()),
                                () -> assertEquals(2, components, out.toString()),
                                () -> assertTrue(componentsErr.contains("--changes cannot be combined"), componentsErr),
                                () -> assertEquals(2, watch, out.toString()),
                                () -> assertTrue(watchErr.contains("--changes cannot be combined"), watchErr),
                                () -> assertEquals(2, file, out.toString()),
                                () -> assertTrue(fileErr.contains("--changes cannot be combined"), fileErr),
                                () -> assertTrue(requests.isEmpty(), requests.toString()));
        }

        /**
         * @param runtime the mock runtime
         * @param args    the verb and its arguments
         * @return the exit code
         */
        private int executeOn(MockRuntime runtime, String... args) throws IOException {
            var environment = new HashMap<String, String>();
            environment.put(MachinePaths.ENV_BASE, runtime.base().toString());
            var self = ProcessHandle.current();
            var start = self.info().startInstant().orElseThrow();
            Files.writeString(runtime.paths().runtimeRecord(),
                                "{\"pid\":" + self.pid() + ",\"start_instant\":\"" + start + "\"}",
                                StandardCharsets.UTF_8);
            var context = new OperatorContext(environment, tempDir, true);
            return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        }
    }

    /** {@code plan settings} and {@code plan report} in German carry no English text the code wrote. */
    @Nested
    @DisplayName("the kind words")
    class KindWords {

        @Test
        @DisplayName("a sub-workflow prefixes its title, and a title that already names its kind keeps it once")
        void inEnglish() throws Exception {
            var planId = Generators.letterStrings(6, 12).next();
            var word = Generators.letterStrings(4, 8).next();
            serve("/api/v1/plans/" + planId + "/process",
                                kinds(planId, "Widget " + word, "phase " + word, "phase" + word));

            int code = executeWithLocale("en", "plan", planId, "--print");
            var output = out.toString();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(output.contains("sub-workflow Widget " + word), output),
                                () -> assertTrue(output.contains("phase " + word), output),
                                () -> assertFalse(output.contains("phase phase " + word), output),
                                () -> assertTrue(output.contains("phase phase" + word), output),
                                () -> assertFalse(output.contains("sub-workflow sub-workflow"), output));
        }

        @Test
        @DisplayName("a title that only starts like the kind word keeps its prefix in German")
        void inGerman() throws Exception {
            var planId = Generators.letterStrings(6, 12).next();
            var word = Generators.letterStrings(4, 8).next();
            serve("/api/v1/plans/" + planId + "/process",
                                kinds(planId, "Bauteil " + word, "Phase " + word, "Phasenplan" + word));

            int code = executeWithLocale("de", "plan", planId, "--print");
            var output = out.toString();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(output.contains("Sub-Workflow Bauteil " + word), output),
                                () -> assertTrue(output.contains("Phase " + word), output),
                                () -> assertFalse(output.contains("Phase Phase " + word), output),
                                () -> assertTrue(output.contains("Phase Phasenplan" + word),
                                                    "a title that does not name the kind keeps its prefix: " + output));
        }

        /**
         * @param planId       the plan the body answers
         * @param subTitle     a sub-workflow's title, which does not name its kind
         * @param namedTitle   a phase's title, which names its kind
         * @param unnamedTitle a phase's title that starts like the kind word without naming it
         * @return the process body with the three nodes
         */
        private static String kinds(String planId, String subTitle, String namedTitle, String unnamedTitle) {
            return """
                                {"plan_id":"%s","current_phase":"execute","phase_state":"running",
                                 "nodes":[
                                   {"node_id":"n-sub","title":"%s","kind":"sub_workflow","state":"running",
                                    "sub_nodes":[],"leaf_tasks":[]},
                                   {"node_id":"n-named","title":"%s","kind":"phase","state":"running",
                                    "sub_nodes":[],"leaf_tasks":[]},
                                   {"node_id":"n-unnamed","title":"%s","kind":"phase","state":"running",
                                    "sub_nodes":[],"leaf_tasks":[]}]}
                                """.formatted(planId, subTitle, namedTitle, unnamedTitle);
        }
    }

    @Nested
    @DisplayName("in German")
    class InGerman {

        @Test
        @DisplayName("the tree names every part in German, never in the runtime's English")
        void treeIsGerman() throws Exception {
            var generatedPlanId = Generators.letterStrings(6, 12).next();
            var phase = "setup" + Generators.letterStrings(3, 6).next().toLowerCase(Locale.ROOT);
            var task = "TASK-" + Generators.integers(1, 99).next();
            serve("/api/v1/plans/" + generatedPlanId + "/process", """
                                {"plan_id":"%s","current_phase":"execute","phase_state":"running",
                                 "pull_request_number":214,
                                 "nodes":[{"node_id":"execute","title":"%s","kind":"phase","state":"running",
                                   "current_run":2,"waits_for":"drain","sub_nodes":[],
                                   "leaf_tasks":[
                                     {"task_id":"%s","role":"implement","harness":"claude","model":"sonnet",
                                      "attempt":1,"status":"done"},
                                     {"task_id":"%s-b","role":"implement","harness":"claude","model":"sonnet",
                                      "attempt":1,"status":"executing",
                                      "off_track":{"signal":"repeating","action":"show","value":5,"threshold":5}}],
                                   "leaf_job":{"kind":"build","status":"queued","waits_slot":true}}]}
                                """.formatted(generatedPlanId, phase, task, task));

            int code = executeWithLocale("de", "plan", generatedPlanId, "--print");
            var output = out.toString();

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(output.contains("Phase " + phase), output),
                                () -> assertTrue(output.contains("Lauf 2"), output),
                                () -> assertTrue(output.contains("Aufgaben: 1 von 2 fertig"), output),
                                () -> assertTrue(output.contains("wartet: drain"), output),
                                () -> assertTrue(output.contains("vom Weg ab: wiederholend"), output),
                                () -> assertTrue(output.contains("wartet auf einen Slot"), output),
                                () -> assertTrue(output.contains("Pull Request #214"), output),
                                () -> assertFalse(output.contains("tasks:"), output),
                                () -> assertFalse(output.contains("waits slot"), output));
        }

        @Test
        @DisplayName("the list titles are German")
        void listTitlesAreGerman() throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/plans".equals(request.target()) && "GET".equals(request.method())) {
                    response.json(200, "{\"plans\":[{\"id\":\"p-001\",\"phase\":\"execute\",\"state\":\"running\",\"title\":\"Implement CLI\"}]}");
                } else if ("/api/v1/epics".equals(request.target()) && "GET".equals(request.method())) {
                    response.json(200, "{\"epics\":[]}");
                } else {
                    response.send(404, null, "");
                }
            });

            var planCode = executeWithLocale("de", "plan");
            var planText = out.toString();
            out.getBuffer().setLength(0);
            err.getBuffer().setLength(0);
            var epicCode = executeWithLocale("de", "epic");

            assertAll(
                                () -> assertEquals(0, planCode, err.toString()),
                                () -> assertTrue(planText.contains("Laufende Pl\u00e4ne:"), planText),
                                () -> assertEquals(0, epicCode, err.toString()),
                                () -> assertTrue(out.toString().contains("Es laufen keine Epics."), out.toString()));
        }

        private final String planId = Generators.letterStrings(6, 12).next();
        private final String aspect = Generators.letterStrings(5, 10).next().toLowerCase();
        private final String value = Generators.letterStrings(4, 8).next().toLowerCase();

        /**
         * Serves the plan's settings with the given choices for the aspect and refuses every write.
         *
         * @param choices the choices the runtime names for the aspect
         */
        private void serveRefusingSettings(List<String> choices) throws IOException {
            serveRefusingSettings(choices, 400, "{\"error\":\"refused\"}");
        }

        /**
         * Serves the plan's settings with the given choices for the aspect and refuses every write
         * with the given answer.
         *
         * @param choices the choices the runtime names for the aspect
         * @param status  the status of the refusal
         * @param body    the body of the refusal
         */
        private void serveRefusingSettings(List<String> choices, int status, String body) throws IOException {
            var choiceList = String.join(",", choices.stream().map(choice -> "\"" + choice + "\"").toList());
            var settings = "{\"plan_id\":\"" + planId + "\",\"revision\":3,\"values\":[{\"aspect\":\"" + aspect
                                + "\",\"value\":\"" + value + "\",\"origin\":\"plan\",\"choices\":[" + choiceList + "]}]}";
            fixture.start((request, response) -> {
                if (("/api/v1/plans/" + planId + "/settings").equals(request.target())) {
                    if ("PUT".equals(request.method())) {
                        response.json(status, body);
                    } else {
                        response.json(200, settings);
                    }
                } else {
                    response.send(404, null, "");
                }
            });
        }

        @Test
        @DisplayName("a value the runtime refuses with 400 invalid_arguments names the cause it sent, in German")
        void refusedInvalidArgumentsNamesItsCause() throws Exception {
            serveRefusingSettings(List.of(), 400, "{\"error\":\"invalid_arguments\"}");

            int code = executeWithLocale("de", "plan", "settings", planId, "--set", aspect + "=" + value);

            assertAll(
                                () -> assertEquals(1, code, out.toString()),
                                () -> assertTrue(err.toString().contains("Die Anfrage wurde nicht angenommen"),
                                                    err.toString()),
                                () -> assertFalse(err.toString().contains("The request was not accepted"),
                                                    err.toString()),
                                () -> assertFalse(err.toString().contains("wird abgelehnt; nichts wurde geändert."),
                                                    err.toString()),
                                () -> assertFalse(err.toString().contains("der Wert passt nicht"), err.toString()));
        }

        @ParameterizedTest(name = "409 {0} names its cause in German")
        @CsvSource({
                            "team_owned, Der Wert gehört dem Team",
                            "base_branch_fixed, Der Basis-Branch ist festgelegt",
                            "plan_ended, Der Plan ist beendet"
        })
        @DisplayName("a coded 409 refusal names the cause the runtime sent, in German")
        void codedConflictNamesItsCause(String refusalCode, String cause) throws Exception {
            serveRefusingSettings(List.of(), 409, "{\"error\":\"" + refusalCode + "\"}");

            int code = executeWithLocale("de", "plan", "settings", planId, "--set", aspect + "=" + value);

            assertAll(
                                () -> assertEquals(1, code, out.toString()),
                                () -> assertTrue(err.toString().contains(cause), err.toString()),
                                () -> assertFalse(err.toString().contains("wird abgelehnt; nichts wurde geändert."),
                                                    err.toString()),
                                () -> assertFalse(err.toString().contains("The "), err.toString()));
        }

        @Test
        @DisplayName("a 422 with any code is no longer special, in German")
        void status422IsNoLongerSpecial() throws Exception {
            serveRefusingSettings(List.of(), 422, "{\"code\":\"invalid_value\"}");

            int code = executeWithLocale("de", "plan", "settings", planId, "--set", aspect + "=" + value);

            var refused = aspect + " = " + value + " wird abgelehnt; nichts wurde geändert.";
            assertAll(
                                () -> assertEquals(1, code, out.toString()),
                                () -> assertTrue(err.toString().lines().anyMatch(("\u2717 " + refused)::equals), err.toString()),
                                () -> assertFalse(err.toString().contains("der Wert passt nicht"), err.toString()),
                                () -> assertFalse(err.toString().contains("is refused"), err.toString()));
        }

        @Test
        @DisplayName("a coded refusal keeps the not-one-of reason first and names the cause after it, in German")
        void codedRefusalKeepsTheChoiceReasonFirst() throws Exception {
            var first = "first-" + Generators.letterStrings(3, 6).next().toLowerCase();
            var second = "second-" + Generators.letterStrings(3, 6).next().toLowerCase();
            serveRefusingSettings(List.of(first, second), 400, "{\"error\":\"invalid_arguments\"}");

            int code = executeWithLocale("de", "plan", "settings", planId, "--set", aspect + "=" + value);

            var lines = err.toString().lines().toList();
            var choiceReason = "wird abgelehnt: er ist keiner von " + first + ", " + second;
            assertAll(
                                () -> assertEquals(1, code, out.toString()),
                                () -> assertTrue(lines.stream().anyMatch(line -> line.endsWith(choiceReason)),
                                                    err.toString()),
                                () -> assertTrue(lines.indexOf(lines.stream()
                                                    .filter(line -> line.endsWith(choiceReason)).findFirst()
                                                    .orElseThrow())
                                                    < lines.indexOf(lines.stream()
                                                    .filter(line -> line.endsWith("Die Anfrage wurde nicht angenommen"))
                                                    .findFirst().orElseThrow()), err.toString()));
        }

        /**
         * Serves the plan's settings once, refuses every write with a code the catalogue does not
         * know and answers every further read of the settings with the given handler.
         *
         * @param reread the answer to the read that explains the refusal
         */
        private void serveRefusalWithFailingReread(FakeRuntimeServer.Handler reread) throws IOException {
            var settings = "{\"plan_id\":\"" + planId + "\",\"revision\":3,\"values\":[{\"aspect\":\"" + aspect
                                + "\",\"value\":\"" + value + "\",\"origin\":\"plan\",\"choices\":[]}]}";
            var firstRead = new AtomicBoolean(true);
            fixture.start((request, response) -> {
                if (("/api/v1/plans/" + planId + "/settings").equals(request.target())) {
                    if ("PUT".equals(request.method())) {
                        response.json(403, "{\"error\":\"refused\"}");
                    } else if (firstRead.getAndSet(false)) {
                        response.json(200, settings);
                    } else {
                        reread.handle(request, response);
                    }
                } else {
                    response.send(404, null, "");
                }
            });
        }

        @Test
        @DisplayName("a refused value whose settings re-read answers no settings record names no cause in German")
        void refusedValueWithUnparsableRereadNamesNoCause() throws Exception {
            serveRefusalWithFailingReread((request, response) -> response.json(200, "{\"values\":["));

            int code = executeWithLocale("de", "plan", "settings", planId, "--set", aspect + "=" + value);

            var refused = aspect + " = " + value + " wird abgelehnt; nichts wurde geändert.";
            assertAll(
                                () -> assertEquals(1, code, out.toString()),
                                () -> assertTrue(err.toString().lines().anyMatch(("\u2717 " + refused)::equals), err.toString()),
                                () -> assertFalse(out.toString().contains("abgelehnt"), out.toString()));
        }

        @Test
        @DisplayName("a refused value whose settings re-read fails in transport names no cause in German")
        void refusedValueWithFailedRereadNamesNoCause() throws Exception {
            serveRefusalWithFailingReread((request, response) -> response.raw("this is no http response\r\n\r\n"));

            int code = executeWithLocale("de", "plan", "settings", planId, "--set", aspect + "=" + value);

            var refused = aspect + " = " + value + " wird abgelehnt; nichts wurde geändert.";
            assertAll(
                                () -> assertEquals(1, code, out.toString()),
                                () -> assertTrue(err.toString().lines().anyMatch(("\u2717 " + refused)::equals), err.toString()),
                                () -> assertFalse(out.toString().contains("abgelehnt"), out.toString()));
        }

        @Test
        @DisplayName("a value of an unknown setting refused names no cause in German")
        void refusedUnknownSettingNamesNoCause() throws Exception {
            serveRefusingSettings(List.of(), 400, "{\"error\":\"refused\"}");
            var unknown = aspect + "x";

            int code = executeWithLocale("de", "plan", "settings", planId, "--set", unknown + "=" + value);

            var refused = unknown + " = " + value + " wird abgelehnt; nichts wurde geändert.";
            assertAll(
                                () -> assertEquals(1, code, out.toString()),
                                () -> assertTrue(err.toString().lines().anyMatch(("\u2717 " + refused)::equals), err.toString()),
                                () -> assertFalse(err.toString().contains("der Wert passt nicht"), err.toString()));
        }

        @Test
        @DisplayName("a refused value outside the choices names them in German")
        void refusedValueOutsideTheChoices() throws Exception {
            // the prefixes keep both choices apart from each other and from the submitted value,
            // which carries no hyphen
            var first = "first-" + Generators.letterStrings(3, 6).next().toLowerCase();
            var second = "second-" + Generators.letterStrings(3, 6).next().toLowerCase();
            serveRefusingSettings(List.of(first, second));

            int code = executeWithLocale("de", "plan", "settings", planId, "--set", aspect + "=" + value);

            assertAll(
                                () -> assertEquals(1, code, out.toString()),
                                () -> assertTrue(err.toString().contains("er ist keiner von " + first + ", " + second),
                                                    err.toString()),
                                () -> assertFalse(err.toString().contains("it is not one of"), err.toString()));
        }

        @Test
        @DisplayName("a refused value among the choices names no false cause in German")
        void refusedValueAmongTheChoices() throws Exception {
            var other = "other-" + Generators.letterStrings(3, 6).next().toLowerCase();
            serveRefusingSettings(List.of(value, other));

            int code = executeWithLocale("de", "plan", "settings", planId, "--set", aspect + "=" + value);

            var refused = aspect + " = " + value + " wird abgelehnt; nichts wurde geändert.";
            assertAll(
                                () -> assertEquals(1, code, out.toString()),
                                () -> assertTrue(err.toString().lines().anyMatch(("\u2717 " + refused)::equals), err.toString()),
                                () -> assertFalse(err.toString().contains("keiner von"), err.toString()),
                                () -> assertFalse(err.toString().contains("is refused"), err.toString()),
                                () -> assertFalse(out.toString().contains("abgelehnt"), out.toString()));
        }

        @Test
        @DisplayName("a refused removal names the setting and no false cause in German")
        void refusedRemovalNamesNoCause() throws Exception {
            var first = "first-" + Generators.letterStrings(3, 6).next().toLowerCase();
            serveRefusingSettings(List.of(first, value));

            int code = executeWithLocale("de", "plan", "settings", planId, "--remove", aspect);

            var refused = "Den eigenen Wert des Plans für " + aspect + " zu entfernen, wird abgelehnt; "
                                + "nichts wurde geändert.";
            assertAll(
                                () -> assertEquals(1, code, out.toString()),
                                () -> assertTrue(err.toString().lines().anyMatch(("\u2717 " + refused)::equals), err.toString()),
                                () -> assertFalse(err.toString().contains("keiner von"), err.toString()),
                                () -> assertFalse(err.toString().contains("is refused"), err.toString()),
                                () -> assertFalse(out.toString().contains("abgelehnt"), out.toString()));
        }

        @Test
        @DisplayName("the plan's settings name their origin in German")
        void settingsListInGerman() throws Exception {
            serveRefusingSettings(List.of());

            int code = executeWithLocale("de", "plan", "settings", planId);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains("Einstellungen · " + planId), out.toString()),
                                () -> assertTrue(out.toString().contains("vom Plan"), out.toString()),
                                () -> assertFalse(out.toString().contains("from the plan"), out.toString()));
        }

        @Test
        @DisplayName("the completion report counts its unmeasured tasks in German")
        void reportCountsUnmeasuredInGerman() throws Exception {
            serve("/api/v1/plans/" + planId + "/completion",
                                COMPLETION_REPORT.replaceFirst("\"unmeasured\": 0", "\"unmeasured\": 2"));

            int code = executeWithLocale("de", "plan", "report", planId, "--tokens");

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(out.toString().contains("2 nicht gemessen"), out.toString()),
                                () -> assertFalse(out.toString().contains("not measured"), out.toString()));
        }
    }

    @Nested
    @DisplayName("plan chat (D1 wire contract)")
    class PlanChatWire {

        @Test
        @DisplayName("plan chat rejects --message with exit code 2")
        void rejectsMessageFlag() {
            var planId = Generators.letterStrings(5, 10).next().toLowerCase();
            var msg = Generators.letterStrings(5, 10).next();

            int code = execute("plan", "chat", planId, "--message", msg);

            assertEquals(2, code, err.toString());
        }

        @Test
        @DisplayName("plan chat --no-input refuses with exit code 3 and operator.actions.chat.no_input")
        void noInputRefuses() {
            var planId = Generators.letterStrings(5, 10).next().toLowerCase();

            int code = execute("plan", "chat", planId, "--no-input");

            assertAll(
                                () -> assertEquals(StartDialogue.EXIT_MISSING_INPUT, code, out + "\n" + err),
                                () -> assertTrue(out.toString().contains(
                                                                        "The chat needs you at every turn; --no-input refuses it."),
                                                    out.toString()));
        }

        @Test
        @DisplayName("plan chat opens an unseeded plan chat on running-work via POST")
        void opensUnseededPlanChatOnRunningWork() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
                var environment = new HashMap<String, String>();
                environment.put(MachinePaths.ENV_BASE, runtime.base().toString());
                var self = ProcessHandle.current();
                var start = self.info().startInstant().orElseThrow();
                Files.writeString(runtime.paths().runtimeRecord(),
                                    "{\"pid\":" + self.pid() + ",\"start_instant\":\"" + start + "\"}",
                                    StandardCharsets.UTF_8);
                var context = new OperatorContext(environment, tempDir, true,
                                    ClientEnvironment.capture(environment),
                                    () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]),
                                                        new ByteArrayOutputStream()),
                                    null);

                int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                                    "plan", "chat", "relay-auth-v2");

                assertAll(
                                    () -> assertEquals(0, code, err.toString()),
                                    () -> assertTrue(out.toString().contains("relay-auth-v2"), out.toString()));
            }
        }

        @Test
        @DisplayName("retry after a failed turn POST reuses the same client_turn_id")
        void retryReusesClientTurnId() throws Exception {
            var planId = Generators.letterStrings(5, 10).next().toLowerCase();
            var text = Generators.letterStrings(6, 12).next();
            var turnIds = new ArrayList<String>();
            var chatJson = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + planId + "\"},"
                                + "\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[]}";
            var repliedJson = "{\"id\":\"C-1\",\"subject\":{\"kind\":\"plan\",\"id\":\"" + planId + "\"},"
                                + "\"role\":{\"name\":\"replan\",\"model\":\"sonnet\"},\"scope\":\"plan\","
                                + "\"state\":\"chat.turn\",\"context\":{\"knows\":[],\"as_of\":\"2026-10-16T10:00:00Z\"},"
                                + "\"turns\":[{\"turn_id\":\"T-1\",\"kind\":\"message\",\"author\":\"operator\","
                                + "\"status\":\"complete\",\"format\":\"plain\",\"untrusted\":false,"
                                + "\"text\":\"" + text + "\",\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:00Z\"},"
                                + "{\"turn_id\":\"T-2\",\"kind\":\"message\",\"author\":\"replan\","
                                + "\"status\":\"complete\",\"format\":\"markdown\",\"untrusted\":false,\"model\":\"sonnet\","
                                + "\"text\":\"ok\",\"steps\":[],\"refs\":[],\"at\":\"2026-10-16T10:00:01Z\"}]}";
            var attempts = new AtomicInteger();
            var opened = new AtomicBoolean();
            fixture.start((request, response) -> {
                var target = request.target();
                if (("/api/v1/plans/" + planId + "/actions").equals(target)) {
                    response.json(200, "{\"subject_id\":\"" + planId + "\",\"subject_kind\":\"plan\",\"state\":\"running\","
                                        + "\"actions\":[{\"action\":\"chat\",\"available\":true}]}");
                } else if (("/api/v1/plans/" + planId + "/chat").equals(target) && "POST".equals(request.method())) {
                    opened.set(true);
                    response.json(201, chatJson);
                } else if (("/api/v1/plans/" + planId + "/chat").equals(target) && "GET".equals(request.method())) {
                    response.json(200, attempts.get() >= 2 ? repliedJson : chatJson);
                } else if (("/api/v1/plans/" + planId + "/chat/turns").equals(target)
                                    && "POST".equals(request.method())) {
                    var parsed = JsonTree.parse(request.bodyText());
                    if (parsed instanceof Map<?, ?> map && map.get("client_turn_id") instanceof String id) {
                        turnIds.add(id);
                    }
                    if (attempts.incrementAndGet() == 1) {
                        response.json(500, "{\"error\":\"internal_error\"}");
                    } else {
                        response.json(202, "{\"turn_id\":\"T-1\"}");
                    }
                } else {
                    response.send(404, null, "");
                }
            });
            var typed = (text + "\n\ny\n").getBytes(StandardCharsets.UTF_8);
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()),
                                () -> new DumbTerminal(new ByteArrayInputStream(typed), new ByteArrayOutputStream()),
                                null);

            int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err),
                                "plan", "chat", planId);

            assertAll(
                                () -> assertEquals(0, code, err.toString()),
                                () -> assertTrue(opened.get(), "chat should be opened via POST"),
                                () -> assertEquals(2, attempts.get(), "expected two POST calls: " + attempts.get()),
                                () -> assertEquals(2, turnIds.size(), "expected two POST attempts: " + turnIds),
                                () -> assertEquals(turnIds.get(0), turnIds.get(1),
                                                    "retry must keep the same client_turn_id: " + turnIds));
        }
    }
}

